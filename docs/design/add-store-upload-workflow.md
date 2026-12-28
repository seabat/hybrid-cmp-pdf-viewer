# ストア（Google Play / App Store Connect）へのアップロードの自動化 設計ドキュメント

- 起点ブランチ: `develop`（640c82d。PR #23 のアップロード鍵による署名と、PR #22 の iOS Bundle ID 変更を含む）
- 作業ブランチ: `feature/add-store-upload-workflow`（`develop` から作る）
- 参考資料: 別リポジトリ ramen-note の `docs/release-automation.md` と、同リポジトリの `.github/workflows/`・`fastlane/`（読み取りのみ。ramen-note 側は変更しない）

## 1. 目的・背景

今はリリースのたびに、手元で Android の AAB を署名して Play Console に上げ、iOS は Xcode で Archive して App Store Connect に上げている。
Git Flow の release ブランチへのマージをきっかけに、GitHub Actions が両 OS のリリースビルドを作って各ストアのテスト配信まで上げるようにし、
手作業の手順と、署名鍵を手元で扱う機会を減らす。公開（製品版への昇格・審査への提出）の判断は今までどおり人が行う。

## 2. スコープ / スコープ外

### スコープ

- GitHub Actions のワークフロー 2 本（Android 用・iOS 用。別ファイル・別の同時実行グループ）
- fastlane の lane 2 本（`android internal` / `ios internal`）と、lane が使う補助関数（バージョン・リリースノートの読み取り、事前チェック）
- Ruby / fastlane / Xcode の版の固定（`.ruby-version`・`Gemfile`・`Gemfile.lock`・`.xcode-version`）
- 秘密情報は GitHub の Environment の Secrets で渡す。リポジトリには入れない
- 運用ドキュメント `docs/release-automation.md`（流れ、初回だけ必要な設定、Secrets の一覧、失敗したときの対処）
- iOS のリリースビルドに必要な最小限のプロジェクト設定（決定-7 の輸出コンプライアンスの申告、CI でスキームが見つからない場合の共有スキーム）
- `.gitignore` に fastlane の出力などを追加（決定-8 により手元の AAB の出力先 `androidApp/release/` も）

### スコープ外

- ストアへの実際のアップロード（Secrets が未設定で、承認前のため。初回の実行はユーザーが次の実際のリリースで行う）
- GitHub の Environment・Secrets・Ruleset の設定、Play Console / App Store Connect / Apple Developer での設定（ユーザーが `docs/release-automation.md` の手順で行う。このブランチでは手順を書くだけ）
- 製品版への昇格・審査への提出の自動化
- PR ごとのビルド・テストを回す CI（今回はストアへのアップロードだけ）
- `androidApp/build.gradle.kts` の署名処理の変更（PR #23 の環境変数 4 つをそのまま使う）
- Crashlytics 等へのシンボル送信（このアプリは使っていない）
- バージョン番号の自動採番（`seabat-skills:increment-app-version` で上げた値をそのまま使う）
- スキル（`seabat-skills:create-pr-to-release` 等）の変更

## 3. 受け入れ条件

前提: 8 節の決定（決定-1〜8 はすべて A）に基づく条件。
GitHub Actions・ストアでしか確かめられない条件（AC-11〜AC-16）は、Secrets と ストア側の設定をユーザーが済ませた後に、ユーザーが手動で確かめる。

### 手元で確かめる条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | `actionlint` で `.github/workflows/` の 2 つのワークフローを検査すると、エラーが 0 件である | [端末] |
| AC-2 | `bundle exec fastlane lanes` を実行すると、`android internal` と `ios internal` の 2 つの lane が一覧に表示される（Fastfile が読み込める） | [端末] |
| AC-3 | Android の lane を、`PLAY_SERVICE_ACCOUNT_JSON`・`ANDROID_UPLOAD_KEYSTORE_PATH`・`ANDROID_UPLOAD_KEYSTORE_PASSWORD`・`ANDROID_UPLOAD_KEY_ALIAS`・`ANDROID_UPLOAD_KEY_PASSWORD` のいずれかが空の状態で実行すると、Gradle のビルドが始まる前に、空の変数名を示すメッセージで失敗する | [端末] |
| AC-4 | iOS の lane を、`ASC_KEY_ID`・`ASC_ISSUER_ID`・`ASC_KEY_P8`・`IOS_PROFILE_NAME` のいずれかが空の状態で実行すると、ビルドが始まる前に、空の変数名を示すメッセージで失敗する | [端末] |
| AC-5 | 対象の版のリリースノート（`metadata/release-notes/<versionName>.md`）について、ファイルがない・「App Store / Google Play 掲載文」節がない・節の本文が空・Play の上限 500 文字を超える・TestFlight の上限 4000 バイトを超える、のそれぞれで、lane はビルドの前に理由を示すメッセージで止まる | [端末] |
| AC-6 | Android の `versionName` / `versionCode` と iOS の `MARKETING_VERSION` / `CURRENT_PROJECT_VERSION` が一致しないとき、iOS の lane はビルドの前に「一致していない」旨と両方の値を示して止まる | [端末] |
| AC-7 | `iosApp/Configuration/Config.xcconfig` から求めた Bundle ID（`dev.seabat.cmp.pdfviewer` + `TEAM_ID`）が fastlane に設定した Bundle ID と異なるとき、iOS の lane はビルドの前に両方の値を示して止まる | [端末] |
| AC-8 | テスト用に作ったダミーのアップロード鍵を 4 つの環境変数で渡して `./gradlew :androidApp:bundleRelease` を実行すると、`jarsigner -verify` で署名済みと判定される AAB ができる | [端末] |
| AC-9 | リポジトリを新しく clone した作業コピー（`xcuserdata` がない状態）で、`xcodebuild -list -project iosApp/iosApp.xcodeproj` にスキーム `iosApp` が表示され、そのスキームの Release 構成の Archive（署名なし: `CODE_SIGNING_ALLOWED=NO`）が成功する | [端末] |
| AC-10 | プロファイルの既存の検証（`ktlintCheck`・`lintDebug`・`allTests`・Android と iOS の Debug ビルド）が、変更前と同じく成功する | [端末] |

### ユーザーが GitHub / ストアで確かめる条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-11 | `release/x.y.z` を作っただけの push では、2 つのワークフローのジョブ `upload` がスキップされ、ストアには何も上がらない | [端末] |
| AC-12 | `develop`・`feature/*`・`main` への push では、2 つのワークフローが起動しない | [端末] |
| AC-13 | `release/x.y.z` へ PR をマージすると、Android のワークフローが成功し、Play Console の内部テストトラックにその versionCode のリリースができ、リリースノートが入っている | [端末] |
| AC-14 | `release/x.y.z` へ PR をマージすると、iOS のワークフローが成功し、App Store Connect にそのバージョン・ビルド番号のビルドが上がり、TestFlight の内部テストグループに配信され、「テスト内容」にリリースノートが入っている。輸出コンプライアンスの質問で止まっていない | [端末] |
| AC-15 | Environment に Secret が 1 つでも登録されていない状態で実行すると、ジョブはビルドの前に、欠けている Secret 名を示して失敗し、ストアには何も上がらない | [端末] |
| AC-16 | App Store Connect に同じ版で同じか大きいビルド番号が既にあるとき、iOS のジョブはビルドの前に止まり、番号を上げる必要がある旨を表示する | [端末] |

## 4. 変更方針

全体は ramen-note の仕組み（Git Flow の `release/x.y.z` へのマージで、fastlane で両 OS の内部テストへ配信）に合わせる。
このリポジトリとの違いは「4.6 ramen-note との違い」にまとめる。

### 4.1 全体の流れ

```
develop ── start-release-branch ──► release/x.y.z         ※作成の push ではジョブをスキップ（AC-11）
                                         │
  準備の PR（create-pr-to-release: 版の更新 + リリースノート）をマージ
                                         ├─► android-release.yml（ubuntu、Environment: google-play）
                                         │     鍵を復元 → fastlane android internal
                                         │       事前チェック → bundleRelease（アップロード鍵で署名）→ Play 内部テスト
                                         └─► ios-release.yml（xcode-27、Environment: app-store-connect）
                                               署名の材料を復元 → fastlane ios internal
                                                 事前チェック → 番号チェック → Archive（手動署名）→ TestFlight 内部テスト
  人が確認 → Play Console で製品版へ昇格 / App Store Connect で審査へ提出（手動）
```

### 4.2 GitHub Actions のワークフロー（`.github/workflows/`）

共通（決定-1: A）:

- きっかけは `push: branches: ['release/**']` だけ。`workflow_dispatch` は置かない（誤ったブランチから上げてビルド番号を消費するのを防ぐ。番号は取り消せない）
- ジョブ `upload` に `if: ${{ !github.event.created }}` を付け、ブランチを作った push ではスキップする（作成時はまだ版を上げていないため）
- `permissions: contents: read`
- `concurrency: group: <android|ios>-release-${{ github.event.created }}`、`cancel-in-progress: false`（途中で止めるとストア側に中途半端な状態が残りうるため順番待ち。作成の push が待機中の配信を押し出さないよう、グループ名に `created` を含める）
- Secrets は Environment（`google-play` / `app-store-connect`）に置き、Deployment branches を `release/*` だけに制限する（設定はユーザー。手順は運用ドキュメント）
- 各 Secret は使うステップの `env:` にだけ渡し、空なら `::error::Secret <名前> が設定されていません` で止める
- Action の版（2026-12-28 に各リポジトリの Release で確認）:
  - GitHub 公式はメジャーのタグで固定: `actions/checkout@v7`（最新 v7.0.1）、`actions/setup-java@v6`（最新 v6.3.0）
  - 第三者はコミット SHA で固定し、行末に版をコメントする: `ruby/setup-ruby@34b365e1e32b15356c6b9ac5c747c8bcfc9ffd5b # v1.353.0`（同じジョブで Secrets を使うため、タグの付け替えによる改ざんを防ぐ）
  - 実装時に最新を確かめ直してよい（版を上げた場合は本書を直す）
- Java は `setup-java`（`distribution: temurin`、`java-version: "21"`、`cache: gradle`）。Gradle の daemon は `gradle/gradle-daemon-jvm.properties` の JetBrains 21 を foojay から自動で取るため、`setup-java` の JDK は Gradle の起動用

`android-release.yml`:

| ステップ | 内容 |
|---|---|
| ランナー | `ubuntu-latest`、`timeout-minutes: 60` |
| アップロード鍵を復元 | Secret `ANDROID_UPLOAD_KEYSTORE_BASE64` を `$RUNNER_TEMP/upload.jks` に戻す |
| ビルドして内部テストへ | `bundle exec fastlane android internal`。`env:` で `PLAY_SERVICE_ACCOUNT_JSON` と、PR #23 の 4 つの環境変数（`ANDROID_UPLOAD_KEYSTORE_PATH=$RUNNER_TEMP/upload.jks`、残り 3 つは同名の Secrets）を渡す |
| 後片付け | `if: always()` で `upload.jks` を消す |

`ios-release.yml`:

| ステップ | 内容 |
|---|---|
| ランナー | `runs-on: xcode-27`（actions/runner-images の Xcode 27 イメージ。arm64）、`timeout-minutes: 150` |
| Xcode を選ぶ | `.xcode-version`（`27.2`。手元の Xcode 27.2 と同じ）の `/Applications/Xcode_<版>.app` を `xcode-select`。なければ止める（ランナーの既定 Xcode は 27.1 のため、固定しないと手元と変わる） |
| 署名の材料を復元（決定-5: A） | 一時キーチェーン（パスワードは毎回ランダム）に配布用証明書 `.p12` を入れ、App Store 用プロファイルをインストールし、プロファイルの名前と UUID を `GITHUB_ENV` に出す（`IOS_PROFILE_NAME` / `IOS_PROFILE_UUID`。秘密ではない）。証明書のパスワードはこのステップにだけ渡す |
| ビルドして TestFlight へ | `bundle exec fastlane ios internal`。`env:` で `ASC_KEY_ID`・`ASC_ISSUER_ID`・`ASC_KEY_P8` を渡す |
| 後片付け | `if: always()` でキーチェーン・プロファイル・`.p12` を消す |

### 4.3 fastlane（`fastlane/`）

- `Appfile`: `package_name("dev.seabat.cmp.pdfviewer")`（`androidApp/build.gradle.kts` の `applicationId`）、iOS は `app_identifier("dev.seabat.cmp.pdfviewer")`・`team_id("ZH27S3CKAJ")`（`project.pbxproj` の `DEVELOPMENT_TEAM`。秘密ではなくリポジトリに既にある値）
- `release_helpers.rb`: Fastfile の DSL を含まない純粋な Ruby の関数群（`bundle exec ruby` から直接呼んで AC-5〜AC-7 を確かめられるようにする）
  - Android のバージョン: `androidApp/build.gradle.kts` の `versionName = "…"` / `versionCode = …` を読む
  - iOS のバージョン・Bundle ID: **`iosApp/Configuration/Config.xcconfig`** の `MARKETING_VERSION` / `CURRENT_PROJECT_VERSION` / `PRODUCT_BUNDLE_IDENTIFIER` / `TEAM_ID` を読み、`$(TEAM_ID)` を展開する（このリポジトリはバージョンを pbxproj ではなく xcconfig に置いている）
  - リリースノート: `metadata/release-notes/<versionName>.md` の「`## App Store / Google Play 掲載文`」節の本文を取り出す（決定-6: A。書式は `seabat-skills:create-pr-to-release` の既定と同じ）
  - 上限の検査: Play 500 文字、TestFlight 4000 バイト（UTF-8）
  - 必須の環境変数の検査: 空の変数名を並べて `UI.user_error!`
- `Fastfile` の `android internal`:
  1. 必須の環境変数（AC-3 の 5 つ）を確かめる
  2. `PLAY_SERVICE_ACCOUNT_JSON` を Ruby の変数へ移し、`ENV.delete` する（Gradle の子プロセスは環境変数を受け継ぐため、ビルド中に動く第三者のプラグイン・KSP の処理系に署名鍵と Play の鍵の両方を読ませない）
  3. バージョンとリリースノートを読み、`fastlane/metadata/android/ja-JP/changelogs/<versionCode>.txt` に書き出す（500 文字超なら止める）
  4. `./gradlew :androidApp:bundleRelease`（PR #23 の処理で署名される）
  5. `upload_to_play_store(track: "internal", release_status: "completed", aab: <AAB のパス>, json_key_data: <2 の値>, skip_upload_apk: true, skip_upload_metadata: true, skip_upload_images: true, skip_upload_screenshots: true)`（Play Console で手入力している掲載情報を上書きしない。`supply` の既定は「上げる」）— 決定-3
- `Fastfile` の `ios internal`:
  1. 必須の環境変数（AC-4 の 4 つ）を確かめ、`ASC_*` を Ruby の変数へ移して `ENV.delete` する（Xcode の Run Script が `./gradlew :shared-ui:embedAndSignAppleFrameworkForXcode` を呼び、環境変数が Gradle に受け継がれるため）
  2. iOS と Android のバージョンが一致するか確かめる（AC-6。リリースノートのファイル名を共有するため）
  3. xcconfig から求めた Bundle ID と Appfile の値が一致するか確かめる（AC-7。`TEAM_ID` を手元用に入れたまま commit した場合に、別アプリとして上げるのを防ぐ）
  4. リリースノートを読む（4000 バイト超なら止める）
  5. `app_store_connect_api_key(key_id:, issuer_id:, key_content:)`（キーはメモリ上だけ）
  6. `latest_testflight_build_number(version: <MARKETING_VERSION>)` と比べ、`CURRENT_PROJECT_VERSION` が大きくなければ止める（AC-16。macOS ランナーの費用がかかる Archive の前に止める）
  7. `update_code_signing_settings(use_automatic_signing: false, targets: ["iosApp"], build_configurations: ["Release"], code_sign_identity: "Apple Distribution", profile_name: ENV["IOS_PROFILE_NAME"], team_id:)` でランナー上の作業コピーだけ手動署名に切り替える。リポジトリの pbxproj（Automatic / Apple Development）は変えない
  8. `build_app(project: "iosApp/iosApp.xcodeproj", scheme: "iosApp", configuration: "Release", export_method: "app-store", export_options: { provisioningProfiles: { <Bundle ID> => <プロファイル名> } }, output_directory: "fastlane/build")`。終了後（失敗時も `ensure`）に pbxproj を元の内容へ戻す
  9. `upload_to_testflight(changelog: <ノート>, groups: [TESTFLIGHT_INTERNAL_GROUP], distribute_external: false, submit_beta_review: false, wait_processing_timeout_duration: 2700)`（`submit_beta_review` の既定は true のため明示的に止める。処理待ちの既定は「上限なし」のため 45 分で打ち切り、ジョブの強制終了より先に理由を出す）— 決定-4。`TESTFLIGHT_INTERNAL_GROUP` はグループ名が未定のため仮の値 `Internal Testers` にし、定数の横のコメントと運用ドキュメントに「App Store Connect の内部テストグループ名と一致させる（一致しないとどのグループにも配信されない）」と書く
- 版（2026-12-28 に確認）: fastlane は `2.243.0`（最新）を `Gemfile.lock` で固定。Ruby は `.ruby-version` に `3.4`（手元 3.4.3）。`Gemfile.lock` には Linux（`x86_64-linux`）と macOS（`arm64-darwin`）の両方のプラットフォームを入れる（`bundle lock --add-platform`。CI の ubuntu で `bundler-cache` が失敗しないため）

### 4.4 iOS プロジェクトの設定

- 輸出コンプライアンス（決定-7: A）: `iosApp/iosApp/Info.plist` に `ITSAppUsesNonExemptEncryption` = `NO` を足す（未設定だと、ビルドごとに App Store Connect で質問に答えるまで TestFlight で配信できない）
- 共有スキーム: このリポジトリには `xcshareddata/xcschemes/` がなく、手元のスキームは `xcuserdata`（`.gitignore` 対象）にしかない。新しく clone した作業コピーで `xcodebuild -list` にスキーム `iosApp` が出るかを AC-9 の手順で確かめ、出なければ Xcode の「Manage Schemes」で `iosApp` を Shared にして `iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme` を commit する（`.gitignore` は `!*.xcodeproj/xcshareddata/` で既に許可している）
- Bundle ID・バージョン・署名方式（Automatic）は変えない

### 4.5 運用ドキュメント（`docs/release-automation.md`）

ramen-note の資料の構成（共通 → Android → iOS）にならい、このリポジトリの値で書く。秘密の値は書かない（Secret の名前と、取り出し方だけ）。

- リリースの流れ（`start-release-branch` → 準備の PR → 修正のたびにビルド番号を上げる → `finish-release-branch` → 手動で公開）
- きっかけと、ユーザーが設定する GitHub の Environment（`google-play` / `app-store-connect`、Deployment branches は `release/*`）と Ruleset（`release/**` への直接 push の禁止。今のリポジトリには `main-develop` しかない）
- Secrets の一覧（下表）と、Base64 にするコマンド
- 初回だけ必要な設定（Google Cloud のサービスアカウント、Play Console の権限・内部テスター、アップロード鍵とアプリ署名鍵が別であることの確認、Apple Distribution 証明書、App Store 用プロファイル（App ID `dev.seabat.cmp.pdfviewer`）、App Store Connect の API キー（App Manager）、TestFlight の内部テストグループ）
- 片方だけ失敗したとき、失敗したときの症状と対処、証明書・プロファイルの期限切れ、鍵が漏れたとき
- 手元から lane を実行する場合（実際にアップロードされ番号を消費する注意）
- 初回の動かし方（自動化のためだけに番号を消費しないよう、次の実際のリリースの準備の PR で動かす）

| Environment | Secret | 内容 |
|---|---|---|
| `google-play` | `ANDROID_UPLOAD_KEYSTORE_BASE64` | アップロード鍵（.jks）の Base64 |
| `google-play` | `ANDROID_UPLOAD_KEYSTORE_PASSWORD` / `ANDROID_UPLOAD_KEY_ALIAS` / `ANDROID_UPLOAD_KEY_PASSWORD` | PR #23 の環境変数と同じ名前・意味 |
| `google-play` | `PLAY_SERVICE_ACCOUNT_JSON` | サービスアカウントの JSON 鍵の中身 |
| `app-store-connect` | `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` | Apple Distribution 証明書の .p12 の Base64 とそのパスワード |
| `app-store-connect` | `IOS_PROVISIONING_PROFILE_BASE64` | App Store 用プロファイルの Base64 |
| `app-store-connect` | `ASC_KEY_ID` / `ASC_ISSUER_ID` / `ASC_KEY_P8` | App Store Connect API キー（.p8 は中身をそのまま） |

Android の Secret 名は、PR #23 の環境変数名に `_BASE64` を足した 1 つ以外を同じにし、ワークフローでの読み替えを減らす（ramen-note は `KEYSTORE_PASSWORD` 等の短い名前だが、このリポジトリでは揃える）。

### 4.6 ramen-note との違い

| 項目 | ramen-note | このリポジトリ | 理由 |
|---|---|---|---|
| iOS のバージョンの置き場所 | `project.pbxproj` | `iosApp/Configuration/Config.xcconfig` | 既存の構成に合わせる |
| Bundle ID | pbxproj の固定値 | xcconfig の `dev.seabat.cmp.pdfviewer$(TEAM_ID)` | 展開した値を Appfile と照合する（AC-7） |
| アプリの API キー | `local.properties` を Secrets から作る composite action | 不要（このアプリは API キーを使わない） | `build.gradle.kts` に `local.properties` を読む処理がない |
| Crashlytics の dSYM / マッピング | 送る | 送らない | Firebase を使っていない |
| SPM の依存 | あり | なし | pbxproj に Swift Package の参照がない |
| 共有スキーム | あり | ない可能性 → AC-9 で確かめる | 4.4 節 |

## 5. 変更予定ファイル

### 新規

- `.github/workflows/android-release.yml`
- `.github/workflows/ios-release.yml`
- `fastlane/Appfile`
- `fastlane/Fastfile`
- `fastlane/release_helpers.rb`
- `Gemfile`
- `Gemfile.lock`
- `.ruby-version`
- `.xcode-version`
- `docs/release-automation.md`
- （AC-9 で必要と分かった場合のみ）`iosApp/iosApp.xcodeproj/xcshareddata/xcschemes/iosApp.xcscheme`

### 変更

- `.gitignore`: `fastlane/report.xml`、`fastlane/README.md`（fastlane が自動生成）、`fastlane/build/`、`fastlane/metadata/android/`（lane が書き出す一時ファイル）、`vendor/bundle/`、`androidApp/release/`（決定-8）
- `iosApp/iosApp/Info.plist`: `ITSAppUsesNonExemptEncryption` = `NO` を追加（決定-7）

### 削除

- なし

### 変更しないもの

- `androidApp/build.gradle.kts`（PR #23 の署名処理をそのまま使う）、`iosApp/Configuration/Config.xcconfig`、`project.pbxproj`（署名の切り替えは CI の作業コピーだけで行う。共有スキームの追加で pbxproj が変わる場合は差分を確かめる）
- `gradle/libs.versions.toml` と各モジュールの依存（変えないため、CLAUDE.md の「ライセンス一覧の更新」は不要。fastlane はアプリに含まれない）
- `metadata/release-notes/`（このブランチでは作らない。最初の版のノートは `create-pr-to-release` が作る）

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| `.claude/rules/` の 4 ルール（画面追加・ユースケース追加・ダイアログ追加・BuildConfig）はいずれも対象外。`build.gradle.kts` を変えないため `android-buildconfig.md` の判定対象にもならない | プロジェクトのルール（`.claude/rules/`、CLAUDE.md の Rules 節） |
| 依存（`libs.versions.toml`・`build.gradle.kts`）を変えないので、ライセンス一覧の再生成は不要 | CLAUDE.md「ライセンス一覧の更新」 |
| 運用ドキュメント・コメントは日本語 | プロファイル「基本」節の言語、CLAUDE.md（ユーザー） |
| release ブランチの名前 `release/x.y.z` と流れ（start → 準備の PR → finish） | プロファイル「ブランチ」節（Git Flow、`develop`）と、seabat-skills の `start-release-branch`・`create-pr-to-release`・`finish-release-branch` の前提 |
| リリースノートの節名「App Store / Google Play 掲載文」 | `seabat-skills:create-pr-to-release` の既定の書式 |
| 秘密情報は Environment の Secrets、Deployment branches で `release/*` に制限 | 一般知識（GitHub Actions のセキュリティの推奨）、ramen-note の実績 |
| 第三者の Action はコミット SHA で固定 | 一般知識（GitHub の Security hardening for GitHub Actions） |
| Play / ASC の鍵を Gradle・xcodebuild の子プロセスに渡さない（`ENV.delete`） | 一般知識（最小権限）、ramen-note の設計判断 |
| 手動署名は CI の作業コピーだけで切り替え、リポジトリの Automatic 署名は変えない | 一般知識、ramen-note の設計判断（手元の開発の署名を壊さない） |
| fastlane の各アクションの引数（`upload_to_play_store`・`upload_to_testflight`・`update_code_signing_settings`・`app_store_connect_api_key`・`latest_testflight_build_number`） | fastlane 公式ドキュメント（docs.fastlane.tools、Context7 で確認） |

## 7. 影響範囲・デグレ懸念

- アプリのコードは変えないため、画面・機能への影響はない。変わるのは `Info.plist`（キー 1 つの追加）と、場合により共有スキームの追加
  - `ITSAppUsesNonExemptEncryption` は App Store Connect への申告にだけ使われ、アプリの動作は変わらない
  - 共有スキームを足すと、手元の `xcuserdata` のスキームと二重に見える場合がある。手元の Debug ビルド（プロファイルの iOS ビルドのコマンド、操作レシピのビルド手順）が `-scheme iosApp` で通ることを AC-10 で確かめる
- `.gitignore` の追加は、既に追跡しているファイルに当たらないことを `git ls-files -ci --exclude-standard` で確かめる
- リグレッションテスト: プロファイルで「しない」。単体テストは追加しない（Kotlin のコードを変えず、プロファイルの単体テストの対象層がない）
- リスク
  - macOS ランナーの費用: 失敗しても Archive の前に止まるよう、事前チェック（環境変数・バージョン・ノート・Bundle ID・ビルド番号）をすべてビルドの前に置く
  - `xcode-27` ランナーから Xcode 27.2 が消える: 「Xcode を選ぶ」で止まり、メッセージで `.xcode-version` かラベルの見直しを促す
  - 一度上げた番号は取り消せない: `workflow_dispatch` を置かない、作成の push ではスキップ、Ruleset で直接 push を禁止（決定-1）
  - Kotlin/Native の初回ビルドは時間がかかる（キャッシュは Gradle だけ）: iOS は `timeout-minutes: 150`。初回の実行時間を運用ドキュメントに記録して見直す

## 8. 未決事項

> **決定（設計の承認・2026-12-28）**: 未決-1〜8 はすべて A（推奨）に決まった。以下、決定-n は未決-n の A を指す。
>
> | # | 決定 |
> |---|---|
> | 決定-1 | きっかけは `release/**` への push（作成の push はスキップ、`workflow_dispatch` なし）。`release/**` の Ruleset と Environment はユーザーが設定する |
> | 決定-2 | fastlane で実装する |
> | 決定-3 | Android は内部テストトラックに `completed` で上げる |
> | 決定-4 | iOS は処理の完了待ち（最大 45 分）→ 内部テストグループへ配信、テスト内容にノート。グループ名は未定のため仮の `Internal Testers` で実装し、運用ドキュメントに App Store Connect のグループ名と合わせる旨と、グループの自動配信をオフにする旨を書く |
> | 決定-5 | iOS は .p12 + App Store 用プロファイルを Secrets に置き、CI の作業コピーだけ手動署名。API キーは App Manager |
> | 決定-6 | `metadata/release-notes/<versionName>.md` を必須にし、Play のノートと TestFlight のテスト内容に使う |
> | 決定-7 | `Info.plist` に `ITSAppUsesNonExemptEncryption = NO` を足す |
> | 決定-8 | `.gitignore` に `androidApp/release/` を足す |
>
> 以下の各未決事項の表は、判断の記録として残す。

### 未決-1 アップロードのきっかけ

| 選択肢 | 何が起きるか |
|---|---|
| A. `release/**` への push（作成の push はスキップ）+ Ruleset で直接 push を禁止（推奨） | `start-release-branch` → 準備の PR のマージで自動的に両ストアへ上がる。既存のリリース用スキルの流れにそのまま乗る。Ruleset と Environment の設定をユーザーが GitHub で行う必要がある |
| B. 手動実行（`workflow_dispatch`）だけ | 上げるタイミングを毎回人が選べる。誤ったブランチから実行するとビルド番号を消費する（Environment の Deployment branches で `release/*` 以外は止められる）。実行を忘れることがある |
| C. タグ（例: `1.5.0`）の push | `finish-release-branch` の Release 作成後に動く。製品版に出す直前のコードで上がるが、内部テストで確かめてから main へ入れる流れと順序が逆になる |

- **推奨: A**。理由: 既存の Git Flow のスキル（release ブランチ → 準備の PR）と噛み合い、ramen-note で実績がある。B・C を選んだ場合は AC-11・AC-13・AC-14 のきっかけを直す

### 未決-2 アップロードに使う道具

| 選択肢 | 何が起きるか |
|---|---|
| A. fastlane（推奨） | Android・iOS を同じ Fastfile で扱え、事前チェック（番号・ノート）を Ruby で書いて手元でも試せる。Ruby と gem の版の管理（`.ruby-version`・`Gemfile.lock`）が増える |
| B. GitHub Actions のステップだけ（Android は第三者の Play アップロード Action、iOS は `xcodebuild` + `xcrun altool` を shell で） | Ruby が不要。iOS の署名の切り替え・番号の事前チェック・TestFlight のグループ配信を shell で書くことになり、手元で同じ処理を試しにくい。第三者の Action に Play の鍵を渡すことになる |

- **推奨: A**。理由: 両 OS の処理を 1 つの道具で書け、手元で事前チェックを確かめられる（AC-2〜AC-7）。ramen-note と同じ構成で保守の知見を共有できる

### 未決-3 Android のアップロード先

| 選択肢 | 何が起きるか |
|---|---|
| A. 内部テストトラックに「完了（completed）」で上げる（推奨） | 上げた直後に内部テスターへ配信され、Play で再署名されたビルドを実機で確かめてから、Play Console で製品版へ昇格する |
| B. 内部テストトラックに「下書き（draft）」で上げる | 配信は Play Console で人が「公開」を押すまで起きない。確認の手間が 1 つ増える |
| C. 製品版トラックに下書きで上げる | 内部テストを経ずに、Play Console で公開を押せば製品版になる。実機での事前確認の段階がなくなる |

- **推奨: A**。理由: 公開の判断は人に残しつつ、ストア配布のビルドを製品版の前に実機で確かめられる。なお Play Console でアプリの初回のリリース（最初の AAB）は API ではなく手動で上げる必要がある場合があるため、未公開のアプリなら初回だけ手で上げる手順を運用ドキュメントに書く

### 未決-4 iOS の自動化の範囲と TestFlight のグループ名

| 選択肢 | 何が起きるか |
|---|---|
| A. アップロード → 処理の完了待ち（最大 45 分）→ 内部テストグループへ配信、「テスト内容」にノートを入れる（推奨） | マージだけでテスターに届き、処理の失敗もジョブの失敗として分かる。処理待ちの間 macOS ランナーの費用がかかる。グループの「自動配信」はオフにしておく必要がある（lane の配信と重なってエラーになるおそれ） |
| B. アップロードだけ（処理を待たない） | ジョブが短く安い。配信と「テスト内容」の入力は App Store Connect で手で行う（またはグループの自動配信に任せる）。処理の失敗はジョブでは分からず、Apple からのメールで知る |

- **推奨: A**。理由: Android（内部テストへ自動で配信）と揃い、ノートも自動で入る
- 配信先の **内部テストグループの名前** は未定のため、Fastfile の定数 `TESTFLIGHT_INTERNAL_GROUP` に仮の値 `Internal Testers` を書き、運用ドキュメントに「App Store Connect のグループ名と一致させる」と書く（決定-4）
- B を選んだ場合は AC-14 から「配信」「テスト内容」を除く

### 未決-5 iOS の署名方式

| 選択肢 | 何が起きるか |
|---|---|
| A. 配布用証明書（.p12）と App Store 用プロファイルを Secrets に置き、CI の作業コピーだけ手動署名に切り替える。API キーは App Manager ロール（推奨） | 必要な権限が最小。証明書・プロファイルの期限（1 年）ごとに Secrets を差し替える |
| B. クラウド署名（`-allowProvisioningUpdates` + API キー） | 証明書・プロファイルを Secrets に置かなくてよい。API キーに Admin ロールが要り、漏れたときの影響が大きい |
| C. fastlane match | 証明書を暗号化して別のリポジトリ（または保存先）で共有する。1 人の開発では仕組みが重い |

- **推奨: A**。理由: 最小権限で、Android のアップロード鍵と同じ「鍵を Secrets に置く」形になる。リポジトリの Automatic 署名（手元の開発）を変えない

### 未決-6 リリースノートの扱い

| 選択肢 | 何が起きるか |
|---|---|
| A. `metadata/release-notes/<versionName>.md` を必須にし、Play のリリースノートと TestFlight の「テスト内容」に使う（推奨） | `create-pr-to-release` で作ったノートがそのまま両ストアに入る。ノートがないと lane が止まる（AC-5）。初回の `create-pr-to-release` で保存先に `metadata/release-notes/` を答える必要がある（前回のノートがないため） |
| B. ノートを使わない | 準備が楽。Play の「このリリースの新機能」・TestFlight の「テスト内容」は空のまま上がり、必要なら手で入れる |
| C. ファイルがあれば使い、なければ空で上げる | 柔軟だが、入れ忘れに気づけない（fastlane の `supply` はノートがなくても上げてしまう） |

- **推奨: A**。理由: 既存のリリース準備のスキルの成果物を活かせ、入れ忘れをビルドの前に止められる。B を選んだ場合は AC-5 を削除し、AC-6（バージョンの一致）はノートのファイル名の共有が不要になるため残すかを再検討する

### 未決-7 輸出コンプライアンスの申告（`ITSAppUsesNonExemptEncryption = NO`）

| 選択肢 | 何が起きるか |
|---|---|
| A. `Info.plist` に `NO` を足す（推奨） | ビルドごとの「輸出コンプライアンス情報がありません」で TestFlight の配信が止まらない。申告の内容（独自の暗号を使っていない）に責任を持つのはユーザー |
| B. 足さない | ビルドごとに App Store Connect で質問に答えるまで配信されない（未決-4 の A の自動配信が止まる） |

- **推奨: A**。理由: このアプリは通信ライブラリを持たず（外部のページは OS のブラウザで開くだけ）、Face ID など OS 標準の仕組みだけを使っており、独自の暗号を含まない（調査はコードと `libs.versions.toml` の範囲。申告の判断はユーザーが確認すること）

### 未決-8 手元の release ビルドの出力先（`androidApp/release/`）を `.gitignore` に入れるか

| 選択肢 | 何が起きるか |
|---|---|
| A. `.gitignore` に `androidApp/release/` を足す（推奨） | Android Studio の「Generate Signed App Bundle」の出力（`androidApp-release.aab`）を誤って commit しない |
| B. 足さない | `git status` に未追跡で出続け、`git add -A` 等で commit するおそれが残る |

- **推奨: A**。理由: 署名済みのバイナリをリポジトリに入れない。設計時に作業ツリーにこのフォルダがあったため（今は無い）、今後も出る

## 9. ルール・スキル更新の提案

> **承認済み（2026-12-28）**: 提案-1（#1 CLAUDE.md）・提案-2（#2 profile.md の actionlint）はどちらも反映が承認された。反映は別担当が行う。

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | `CLAUDE.md` | 承認要 | 「ライセンス一覧の更新」節の後に「## リリースの自動化」節を追加し、次を書く:「`.github/workflows/`・`fastlane/`・`Gemfile`・`.xcode-version`、アプリのバージョンの置き場所（`androidApp/build.gradle.kts`・`iosApp/Configuration/Config.xcconfig`）、Bundle ID・applicationId を変えるときは、着手前に `docs/release-automation.md` を読む（lane がこれらのファイルの書式を読み取っているため）」 | lane がバージョン・Bundle ID をファイルの書式から読むため、書式を変えるとリリースの時に初めて失敗する。コードを読んでも、その依存関係は fastlane 側を見ないと分からない |
| 2 | `.claude/seabat-skills/profile.md` | 承認要 | 「コマンド」節の「追加検証」行を `actionlint` / 実行条件 `.github/workflows/` を変えたとき に置き換える | ワークフローの構文の誤りは release ブランチへのマージ時まで表に出ず、気づくのが遅れる |

## 10. 受け入れテスト

| ID | 結果 | 備考 |
|---|---|---|
| （未実施） | | |

## 11. 承認の材料

### 設計の承認（1版）

<!-- user-report:design -->
### 要点 release ブランチへのマージで両ストアのテスト配信まで自動で上げる
- 内容: GitHub Actions のワークフローを 2 本（Android 用・iOS 用）と、fastlane の手順を 2 つ追加します。`release/x.y.z` へ PR をマージすると、次のように動きます。
  - Android: アップロード鍵で署名した AAB を作り、Google Play の内部テストに上げる
  - iOS: Archive して App Store Connect に上げ、TestFlight の内部テストグループに配信する
  - 製品版への昇格と審査への提出は、今までどおり手で行う
  - 鍵・パスワード・API キーは GitHub の Environment の Secrets に置き、リポジトリには入れない
  - Secrets は `release/*` ブランチからしか読めないようにする
  - 初回の設定手順・Secrets の一覧・失敗したときの対処を `docs/release-automation.md` に書く
- 理由:
  - 手作業のリリース手順と、手元で署名鍵を扱う機会を減らすため
  - 鍵がない・番号が使用済み・ノートがない、といった失敗は、費用のかかるビルドの前に止める
  - 構成は、別のアプリ ramen-note で動いている仕組みに合わせる
### AC-1 ワークフローの構文検査
- 条件: `actionlint` で 2 つのワークフローを検査すると、エラーが 0 件である
### AC-2 fastlane の読み込み
- 条件: `bundle exec fastlane lanes` で、Android 用と iOS 用の 2 つの手順が一覧に出る
### AC-3 Android の鍵がないときに止まる
- 条件: Play の鍵か、アップロード鍵の 4 つの値のどれかが空のとき、ビルドの前に、空の変数名を示して失敗する
### AC-4 iOS の鍵がないときに止まる
- 条件: App Store Connect の API キーの 3 つの値か、プロファイル名が空のとき、ビルドの前に、空の変数名を示して失敗する
### AC-5 リリースノートの不備で止まる
- 条件: 次のどれかに当たると、ビルドの前に理由を示して止まる
  - その版のノートのファイルがない
  - 「App Store / Google Play 掲載文」の節がない
  - 節の本文が空
  - Play の上限 500 文字を超える
  - TestFlight の上限 4000 バイトを超える
### AC-6 両 OS のバージョンの不一致で止まる
- 条件: Android と iOS のバージョン名またはビルド番号が違うとき、両方の値を示して止まる
### AC-7 Bundle ID の食い違いで止まる
- 条件: `Config.xcconfig` から求めた Bundle ID が、上げる先として設定した `dev.seabat.cmp.pdfviewer` と違うとき、両方の値を示して止まる
### AC-8 アップロード鍵で署名される
- 条件: テスト用のダミーの鍵を環境変数で渡して release の AAB を作ると、署名を検証するコマンドで「署名済み」と判定される
### AC-9 新しく clone しても iOS のリリースビルドができる
- 条件: 新しく clone した状態でスキーム `iosApp` が見つかり、Release 構成の Archive（署名なし）が成功する
### AC-10 既存のビルドとテストが壊れない
- 条件: 次がすべて今までどおり成功する
  - ktlint
  - Android の lint
  - 単体テスト
  - Android の Debug ビルド
  - iOS の Debug ビルド
### AC-11 ブランチを作っただけでは上がらない
- 条件: `release/x.y.z` を作っただけの push では、ジョブが飛ばされ、ストアには何も上がらない（GitHub 上でユーザーが確認）
### AC-12 他のブランチでは動かない
- 条件: `develop`・`feature/*`・`main` への push では、ワークフローが起動しない（GitHub 上でユーザーが確認）
### AC-13 Play の内部テストに上がる
- 条件: `release/x.y.z` へ PR をマージすると、Play Console の内部テストにその番号のリリースができ、リリースノートが入っている（ユーザーが確認）
### AC-14 TestFlight の内部テストに配信される
- 条件: `release/x.y.z` へ PR をマージすると、次がすべて満たされる（ユーザーが確認）
  - App Store Connect にビルドが上がる
  - 内部テストグループに配信される
  - 「テスト内容」にノートが入っている
  - 輸出コンプライアンスの質問で止まっていない
### AC-15 Secret が欠けていると上げない
- 条件: Secret が 1 つでも登録されていないとき、ビルドの前に Secret の名前を示して失敗し、ストアには何も上がらない（ユーザーが確認）
### AC-16 iOS のビルド番号が使用済みなら上げない
- 条件: App Store Connect に、同じ版で同じか大きいビルド番号があるとき、ビルドの前に止まり、番号を上げるよう表示する（ユーザーが確認）
### 未決-1 アップロードのきっかけ
- 決めること: いつストアへ上げる処理を動かすか
- 選択肢:
  - A. `release/**` への push（ブランチを作っただけの push は飛ばす。GitHub の Ruleset で直接 push を禁止する）: 準備の PR をマージすると自動で上がる。既存のリリース用スキル（start-release-branch → create-pr-to-release）の流れにそのまま乗る。Ruleset と Environment の設定を GitHub で手で行う必要がある
  - B. 手動実行だけ: 上げる時を毎回選べる。実行を忘れることがあり、誤ったブランチから動かすと、取り消せないビルド番号を消費する
  - C. タグの push: main へマージした後に動く。内部テストで確かめてから main に入れる、という順序と逆になる
- 推奨: A
- 理由: 今の Git Flow のスキルと噛み合い、ramen-note で実績がある
### 未決-2 アップロードに使う道具
- 決めること: ストアへ上げる処理を何で書くか
- 選択肢:
  - A. fastlane: Android と iOS を 1 つのファイルで書け、事前チェックを手元でも試せる。Ruby と gem の版の管理が増える
  - B. GitHub Actions のステップと shell だけ: Ruby は要らない。iOS の署名の切り替えや番号のチェックを shell で書くことになり、手元で試しにくい。Android では第三者の Action に Play の鍵を渡す
- 推奨: A
- 理由: 両 OS を同じ道具で扱え、ramen-note と同じ構成で知見を共有できる
### 未決-3 Android の上げ先
- 決めること: Google Play のどこに、どの状態で上げるか
- 選択肢:
  - A. 内部テストに「完了」で上げる: すぐ内部テスターに届き、実機で確かめてから Play Console で製品版へ昇格する
  - B. 内部テストに「下書き」で上げる: Play Console で公開を押すまで届かない。手間が 1 つ増える
  - C. 製品版に「下書き」で上げる: 内部テストを経ずに公開できてしまう
- 推奨: A
- 理由: 公開の判断は人に残しつつ、ストアから配られるビルドを事前に実機で確かめられる（アプリが Play で未公開なら、最初の 1 回は手で上げる必要がある場合がある）
### 未決-4 iOS の自動化の範囲と TestFlight のグループ名
- 決めること: iOS をどこまで自動にするか。A の場合は配信先の内部テストグループの名前も決める
- 選択肢:
  - A. アップロード → 処理の完了を待つ（最大 45 分）→ 内部テストグループへ配信し、テスト内容にノートを入れる: マージするだけでテスターに届き、処理の失敗にも気づける。待つ間、macOS ランナーの費用がかかる。グループの「自動配信」はオフにする
  - B. アップロードだけ: ジョブが短く安い。配信とテスト内容の入力は App Store Connect で手で行う。処理の失敗は Apple からのメールで知る
- 推奨: A（グループ名を教えてください。未定なら仮の名前で実装し、手順書に「App Store Connect のグループ名と合わせる」と書きます）
- 理由: Android と同じく、テスト配信まで自動になる
### 未決-5 iOS の署名方式
- 決めること: CI で iOS のアプリにどう署名するか
- 選択肢:
  - A. 配布用証明書（.p12）と App Store 用プロファイルを Secrets に置き、API キーは App Manager の権限にする: 必要な権限が最小。1 年ごとに証明書とプロファイルを作り直して差し替える
  - B. クラウド署名: 証明書を置かなくてよい。API キーに Admin の権限が要り、漏れたときの被害が大きい
  - C. fastlane match: 証明書を別の保存先で共有する仕組み。1 人の開発には重い
- 推奨: A
- 理由: 最小の権限で済み、手元の開発の署名設定（自動）を変えない
### 未決-6 リリースノートの扱い
- 決めること: ストアに載せるリリースノートをどこから入れるか
- 選択肢:
  - A. `metadata/release-notes/<版>.md` を必須にし、Play のリリースノートと TestFlight のテスト内容に使う: create-pr-to-release で作ったノートがそのまま入る。ないと止まる。最初の 1 回は、create-pr-to-release に保存先を `metadata/release-notes/` と答える
  - B. 使わない: 準備は楽。ストアのノートは空のまま上がり、必要なら手で入れる
  - C. あれば使う: 入れ忘れても気づけない
- 推奨: A
- 理由: 既存のリリース準備のスキルの成果を活かせ、入れ忘れをビルドの前に止められる
### 未決-7 輸出コンプライアンスの申告
- 決めること: `Info.plist` に「独自の暗号を使っていない（`ITSAppUsesNonExemptEncryption = NO`）」を書くか
- 選択肢:
  - A. 書く: ビルドのたびに App Store Connect で質問に答えなくても、TestFlight へ配信される。申告の内容に責任を持つのはユーザー
  - B. 書かない: ビルドのたびに質問に答えるまで配信が止まる
- 推奨: A
- 理由: アプリは通信ライブラリを持たず、OS 標準の仕組みだけを使っている（コードの範囲で確認。申告の判断はご自身で確かめてください）
### 未決-8 手元の release ビルドの出力先を git の対象外にするか
- 決めること: `.gitignore` に `androidApp/release/`（Android Studio の署名付きビルドの出力先）を足すか
- 選択肢:
  - A. 足す: 署名済みの AAB を誤って commit しない
  - B. 足さない: 未追跡のまま出続け、誤って commit するおそれが残る
- 推奨: A
- 理由: 署名済みのバイナリをリポジトリに入れないため
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 リリースの自動化に関わるファイルを変えるときの注意を CLAUDE.md に書く
- 対象: `CLAUDE.md`（承認要）
- 変更内容: 「リリースの自動化」節を足し、次のものを変えるときは、先に `docs/release-automation.md` を読むよう書く
  - ワークフロー
  - fastlane
  - アプリのバージョンの書き方
  - Bundle ID
- 理由: 自動アップロードの処理は、バージョンや Bundle ID をファイルの書式から読み取っています。書式を変えても、普段のビルドは通ります。リリースの時に初めて失敗するため、変更の時点で気づけるようにします
### 提案-2 ワークフローを変えたときに構文検査を回す
- 対象: `.claude/seabat-skills/profile.md`（承認要）
- 変更内容: 「追加検証」のコマンドに `actionlint` を入れ、`.github/workflows/` を変えたときだけ実行する
- 理由: ワークフローの書き間違いは、release ブランチへマージしてストアへ上げる時まで表に出ません。開発中の検証で見つけられるようにします
<!-- /user-report -->
