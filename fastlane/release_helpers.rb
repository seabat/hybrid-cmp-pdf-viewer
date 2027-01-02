# リリースの自動化の lane（fastlane/Fastfile）から使う関数。
# App Store Connect・Play・ビルドには触れず、Fastfile の DSL（platform / lane）も含まないため、
# 受け入れテストなどで `bundle exec ruby` から直接読み込んで呼べる。
# 設計と手順は docs/release-automation.md を参照
require "fastlane_core"

# Play のリリースノートの文字数上限（言語ごと）
PLAY_RELEASE_NOTES_LIMIT = 500
# TestFlight の「テスト内容」の上限（UTF-8 のバイト数）。
# fastlane（pilot）はこれを超えると黙って切り詰めるため、lane でバイト数を数えて止める（日本語は1文字が約3バイト）
TESTFLIGHT_CHANGELOG_LIMIT_BYTES = 4000
# seabat-skills:create-pr-to-release が作るリリースノートの、ストアに載せる節の見出し
RELEASE_NOTES_SECTION = "## App Store / Google Play 掲載文"
REPO_ROOT = File.expand_path("..", __dir__)
ANDROID_BUILD_GRADLE = File.join(REPO_ROOT, "androidApp/build.gradle.kts")
IOS_PROJECT = File.join(REPO_ROOT, "iosApp/iosApp.xcodeproj")
IOS_PBXPROJ = File.join(IOS_PROJECT, "project.pbxproj")
# iOS のバージョン・Bundle ID の置き場所（pbxproj ではなく xcconfig に置いている）
IOS_XCCONFIG = File.join(REPO_ROOT, "iosApp/Configuration/Config.xcconfig")

# 環境変数がすべて空でないことを確かめる。空のものはまとめて名前を示して止める
def verify_env!(names)
  missing = names.select { |name| ENV[name].to_s.empty? }
  return if missing.empty?

  FastlaneCore::UI.user_error!("環境変数が設定されていません: #{missing.join(', ')}")
end

# metadata/release-notes/<versionName>.md から「App Store / Google Play 掲載文」節の本文を取り出す。
# Android と iOS の lane で共通に使う
def store_release_notes(version_name)
  path = File.join(REPO_ROOT, "metadata/release-notes/#{version_name}.md")
  FastlaneCore::UI.user_error!("リリースノートがありません: #{path}（versionName #{version_name} のノートを追加してください）") unless File.exist?(path)

  lines = File.readlines(path, chomp: true)
  start = lines.index { |line| line.strip == RELEASE_NOTES_SECTION }
  FastlaneCore::UI.user_error!("#{path} に「#{RELEASE_NOTES_SECTION}」節がありません") if start.nil?

  # 節見出しの次の行から、次の見出しの手前までを本文とする。
  # 見出しは「# の並び + 空白」で判定する（「#PDF」のようなハッシュタグの行で本文が切れないようにする）
  body = lines[(start + 1)..].take_while { |line| !line.match?(/\A#+\s/) }.join("\n").strip
  FastlaneCore::UI.user_error!("#{path} の「#{RELEASE_NOTES_SECTION}」節が空です") if body.empty?
  body
end

# Play のリリースノート（上限 500 文字）を返す
def play_release_notes(version_name)
  notes = store_release_notes(version_name)
  if notes.length > PLAY_RELEASE_NOTES_LIMIT
    FastlaneCore::UI.user_error!("リリースノートが #{notes.length} 文字あり、Play の上限 #{PLAY_RELEASE_NOTES_LIMIT} 文字を超えています")
  end
  notes
end

# TestFlight の「テスト内容」に入れる文（上限 4000 バイト）を返す
def testflight_changelog(version_name)
  notes = store_release_notes(version_name)
  if notes.bytesize > TESTFLIGHT_CHANGELOG_LIMIT_BYTES
    FastlaneCore::UI.user_error!("リリースノートが #{notes.bytesize} バイト（UTF-8）あり、TestFlight の上限 #{TESTFLIGHT_CHANGELOG_LIMIT_BYTES} バイトを超えています（日本語は1文字が約3バイト）")
  end
  notes
end

# androidApp/build.gradle.kts から versionName / versionCode を読む（increment-app-version スキルが更新する値）
def android_version(gradle_path = ANDROID_BUILD_GRADLE)
  gradle = File.read(gradle_path)
  name = gradle[/versionName\s*=\s*"([^"]+)"/, 1]
  code = gradle[/versionCode\s*=\s*(\d+)/, 1]
  FastlaneCore::UI.user_error!("#{gradle_path} から versionName / versionCode を読めませんでした") if name.nil? || code.nil?
  [name, code.to_i]
end

# xcconfig の「KEY = VALUE」を読み、$(KEY) / ${KEY} をファイル内の値で展開した Hash を返す。
# 行末の「//」以降はコメントとして除く（xcconfig の書式）
def read_xcconfig(path = IOS_XCCONFIG)
  FastlaneCore::UI.user_error!("#{path} がありません") unless File.exist?(path)

  raw = {}
  File.readlines(path, chomp: true).each do |line|
    line = line.sub(%r{//.*\z}, "").strip
    next if line.empty? || line.start_with?("#")

    key, value = line.split("=", 2)
    next if value.nil?

    raw[key.strip] = value.strip
  end

  raw.to_h do |key, value|
    expanded = value.gsub(/\$[({](\w+)[)}]/) do
      name = Regexp.last_match(1)
      FastlaneCore::UI.user_error!("#{path} の #{key} が、ファイルにない設定 #{name} を参照しています") unless raw.key?(name)

      raw[name]
    end
    [key, expanded]
  end
end

# Config.xcconfig から MARKETING_VERSION / CURRENT_PROJECT_VERSION を読む（increment-app-version スキルが更新する値）
def ios_version(xcconfig_path = IOS_XCCONFIG)
  config = read_xcconfig(xcconfig_path)
  marketing = config["MARKETING_VERSION"].to_s
  build = config["CURRENT_PROJECT_VERSION"].to_s
  FastlaneCore::UI.user_error!("#{xcconfig_path} から MARKETING_VERSION を読めませんでした") if marketing.empty?
  FastlaneCore::UI.user_error!("#{xcconfig_path} の CURRENT_PROJECT_VERSION が整数ではありません: #{build}") unless build.match?(/\A\d+\z/)

  [marketing, build.to_i]
end

# Config.xcconfig から、$(TEAM_ID) を展開した PRODUCT_BUNDLE_IDENTIFIER を返す
def ios_bundle_identifier(xcconfig_path = IOS_XCCONFIG)
  bundle_id = read_xcconfig(xcconfig_path)["PRODUCT_BUNDLE_IDENTIFIER"].to_s
  FastlaneCore::UI.user_error!("#{xcconfig_path} から PRODUCT_BUNDLE_IDENTIFIER を読めませんでした") if bundle_id.empty?

  bundle_id
end

# iOS と Android のバージョンが一致しているか確かめる（リリースノートのファイル名を共有するため）
def verify_same_version!(ios, android)
  return if ios == android

  FastlaneCore::UI.user_error!("iOS と Android のバージョンが一致していません: iOS #{ios[0]} (#{ios[1]}) / Android #{android[0]} (#{android[1]})" \
                               "（increment-app-version スキルで両方を同じ値にしてください）")
end

# xcconfig から求めた Bundle ID が、上げる先（Appfile の app_identifier）と一致するか確かめる。
# 手元の開発用に TEAM_ID を入れたまま commit すると Bundle ID が変わり、別のアプリとして上げようとするため
def verify_bundle_identifier!(actual, expected)
  return if actual == expected

  FastlaneCore::UI.user_error!("iOS の Bundle ID が上げる先と一致していません: Config.xcconfig #{actual} / fastlane/Appfile #{expected}" \
                               "（Config.xcconfig の TEAM_ID を空に戻してください）")
end

# 今回のビルド番号が TestFlight の直近の番号より大きいか確かめる。
# latest は latest_testflight_build_number の値（そのバージョンで直近にアップロードしたビルドの番号）。
# そのバージョンのビルドがなければ 0 を渡す（ビルド番号は 1 以上なので、そのまま比べてよい）
def verify_new_build_number!(build, latest)
  return if build > latest

  FastlaneCore::UI.user_error!(
    "TestFlight に同じ番号が既にある、またはより大きい番号があります（今回 #{build} / TestFlight の直近の番号 #{latest}）。" \
    "このビルドをアップロード済みなら、App Store Connect でテスト内容の入力と内部テストグループへの配信を手で行ってください。" \
    "新しく上げるなら、increment-app-version スキルで番号を上げてください"
  )
end

# ブロックの実行後（例外の場合も）に、ファイルをブロック前の内容へバイト単位で戻す。
# 署名の切り替えで書き換えた project.pbxproj を元に戻し、手元で lane を実行しても作業ツリーを汚さないために使う
def with_restored_file(path)
  original = File.binread(path)
  begin
    yield
  ensure
    File.binwrite(path, original)
  end
end
