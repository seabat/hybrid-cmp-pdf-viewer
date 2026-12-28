# リリースの自動化（Google Play 内部テスト / TestFlight 内部テスト）

Git Flow の release ブランチ `release/x.y.z`（例: `release/1.1.0`）への PR のマージをきっかけに、Android と iOS の
リリースビルドを作り、各ストアの**内部テスト**へ配信する仕組みの説明と、リリースの流れ・初回だけ必要な設定の手順。

| | Android | iOS |
|---|---|---|
| 配信先 | Google Play の内部テストトラック | TestFlight の内部テストグループ `Internal Testers`（仮の名前。「iOS」の初回設定の 4） |
| ワークフロー | `.github/workflows/android-release.yml` | `.github/workflows/ios-release.yml` |
| lane | `fastlane/Fastfile` の `android internal` | `fastlane/Fastfile` の `ios internal` |
| Environment | `google-play` | `app-store-connect` |
| 公開の判断 | Play Console で製品版へ昇格（手動） | App Store Connect で審査へ提出（手動） |

どちらも内部テストまでを自動にし、公開の判断は人が行う。2つのワークフローは別ファイル・別の同時実行グループで、
互いの失敗・待ちに影響しない。ただし同じ `release/x.y.z` へのマージで両方が動くため、片方だけを直すためにマージし直すと、
成功済みのもう一方も同じ番号で動いて失敗する（共通の「片方だけ失敗したとき」）。

秘密の値（鍵・パスワード・API キー）はリポジトリに置かない。すべて GitHub の Environment の Secrets に置く。

---

## 共通

### リリースの流れ

版ごとに `develop` の先頭から `release/x.y.z` を作り、内部テストで確かめてから `main` と `develop` へマージする。

```
develop ──① 作成（start-release-branch）──► release/x.y.z     ※ジョブはスキップ（番号を消費しない）
                                                │
  ② 準備の PR（create-pr-to-release: 版の更新 + リリースノート）をマージ ─►│→ 配信（Play 内部テスト / TestFlight 内部テスト）
  ③ 修正（必要なときだけ）: 修正 + ビルド番号 +1 → PR をマージ ───────────►│→ 配信（新しい番号）
                                                │
  ④ 終了（finish-release-branch）: release/x.y.z → main・develop の PR をマージ → Release（タグ）を作る → ブランチを削除
  ⑤ 公開: Play Console で製品版へ昇格 / App Store Connect で審査へ提出（手動）
```

1. **作成**: Claude Code で `/seabat-skills:start-release-branch`。`develop` の先頭を指す `release/x.y.z` を作る
   - ⚠️ ブランチを作った push では配信されない（`github.event.created` が真のときジョブ `upload` をスキップする）。
     手元で commit を足してから push でブランチを作ると、その commit を含めて配信されない。版の更新とノートは必ず②の PR で入れる
2. **準備の PR**: `release/x.y.z` から作業ブランチ（例: `prepare/x.y.z`。版番号だけの名前や `release/` 始まりにしない）を作り、
   `/seabat-skills:create-pr-to-release` で版を上げ・ノートを作り、マージ先に `release/x.y.z` を選ぶ。このマージで配信が動く
3. **修正**: 内部テストで不具合が見つかったら、`release/x.y.z` から作業ブランチを作って直し、PR でマージする
   - ⚠️ **修正を入れるたびにビルド番号（Android の `versionCode` / iOS の `CURRENT_PROJECT_VERSION`）を上げる**
     （`/seabat-skills:increment-app-version <同じ versionName>`）。上げないとストア側で「番号が使用済み」になって失敗する
4. **終了**: `/seabat-skills:finish-release-branch` を2回実行する（1回目で PR を作り、人がマージした後の2回目でタグを付けて
   ブランチを消す）。`main` へのマージでは動かず、ブランチを消した push ではジョブ `upload` をスキップする（`github.event.deleted` が真）
5. **公開**: 内部テストで確かめた後、Play Console で製品版へ昇格し、App Store Connect で審査へ提出する
   （App Store の「新機能」はここで手で貼る）

### きっかけ・Environment・Ruleset

- どちらのワークフローも `release/**` への `push` だけで動く。手動実行（`workflow_dispatch`）は置かない
  （誤ったブランチからのアップロードでビルド番号を消費し、取り消せないため）
- ブランチを作った push（`github.event.created`）と消した push（`github.event.deleted`）では、ジョブ `upload` をスキップする
- 続けてマージしたときは順番待ちにする（`cancel-in-progress: false`）。途中で止めるとストア側に中途半端な状態が残りうるため。
  スキップする作成・削除の push が配信の待機中を押し出さないよう、concurrency のグループを作成・削除かどうかで分けている

ユーザーが GitHub で設定するもの:

| 設定 | 内容 |
|---|---|
| Environment `google-play` / `app-store-connect`（Settings → Environments） | Deployment branches and tags を「Selected branches and tags」にし、`release/*`（Ref type: Branch）だけを許可する。許可にないブランチのジョブは「Branch is not allowed to deploy」で止まり、Secrets を読めない |
| Ruleset `release-branches`（Settings → Rules → Rulesets） | 対象 `refs/heads/release/**/*`。force push 禁止・PR 必須（必要な承認の数は 0）。**削除は禁止しない**（終了後に消すため）。Bypass list の Admin の迂回モードは **「For pull requests only」** にする（「Always」だと管理者の直接 push でアップロードが走る） |

- 上の Environment と Ruleset は設定済み（2026-12-28）。Ruleset は `main-develop`（`main`・`develop` が対象）と `release-branches` の2つ。
  Ruleset を消すと、`release/x.y.z` への直接 push でもアップロードが走る
- 承認の数を 0 にしているのは、マージできるのが書き込み権限を持つ人（オーナーと Collaborators）だけで、今はオーナー1人のため。
  1 にしても、オーナーは Admin の迂回で自分の PR をマージできるので守りは変わらない。Collaborators を招待するときは 1 以上に上げる
- Environment のパターンでは `*` が `/` に一致しないため、`release/1.1.0/x` のような名前は許可されない（Git Flow はこの形を使わない）
- 確認のコマンド（読み取りだけ）:

```bash
gh api repos/{owner}/{repo}/environments/google-play/deployment-branch-policies
gh api repos/{owner}/{repo}/environments/app-store-connect/deployment-branch-policies
gh api repos/{owner}/{repo}/rulesets
```

### Secrets の一覧

| Environment | Secret | 内容 |
|---|---|---|
| `google-play` | `ANDROID_UPLOAD_KEYSTORE_BASE64` | アップロード鍵（.jks）の Base64 |
| `google-play` | `ANDROID_UPLOAD_KEYSTORE_PASSWORD` | キーストアのパスワード |
| `google-play` | `ANDROID_UPLOAD_KEY_ALIAS` | 鍵のエイリアス |
| `google-play` | `ANDROID_UPLOAD_KEY_PASSWORD` | 鍵のパスワード |
| `google-play` | `PLAY_SERVICE_ACCOUNT_JSON` | サービスアカウントの JSON 鍵の中身（そのまま貼る） |
| `app-store-connect` | `IOS_DIST_CERT_P12_BASE64` | Apple Distribution 証明書の .p12 の Base64 |
| `app-store-connect` | `IOS_DIST_CERT_PASSWORD` | .p12 のパスワード |
| `app-store-connect` | `IOS_PROVISIONING_PROFILE_BASE64` | App Store 用プロファイルの Base64 |
| `app-store-connect` | `ASC_KEY_ID` / `ASC_ISSUER_ID` | App Store Connect API キーの Key ID / Issuer ID |
| `app-store-connect` | `ASC_KEY_P8` | API キーの .p8 の中身（`-----BEGIN PRIVATE KEY-----` から、そのまま貼る） |

- Android の Secret 名は、`androidApp/build.gradle.kts` の署名の処理が読む環境変数（`ANDROID_UPLOAD_*`）と同じにしている
  （鍵のファイルのパス `ANDROID_UPLOAD_KEYSTORE_PATH` だけは、ワークフローが `_BASE64` から復元した先を渡す）
- 各 Secret は使うステップの `env:` にだけ渡す。空のときは、ビルドの前に名前を示して止まる
- Base64 にするコマンド（macOS。クリップボードに入る）:

```bash
base64 -i upload-keystore.jks | pbcopy
base64 -i dist_cert.p12 | pbcopy
base64 -i <プロファイル>.mobileprovision | pbcopy
```

### 片方だけ失敗したとき（既知の制約）

Android と iOS は同じ `release/x.y.z` への `push` で動く。片方が成功し、もう片方だけが失敗したとき、
**直すために `release/x.y.z` へマージし直すと、成功済みの側も同じ番号でもう一度動き、その番号は使用済みのため失敗する**。

1. リポジトリの変更なしで直るもの（一時的なエラー、Secrets・ストア側の設定）なら、失敗した側だけを Actions 画面の
   「Re-run jobs」で再実行する。マージし直さないので、成功済みの側は動かない
2. リポジトリの変更（リリースノート・コード等）が要るなら、次のどちらかにする
   - **番号を変えずにマージし直す**: 成功済みの側の失敗は「番号が使用済み」によるもので、ストアには何も起きないため無視してよい
     （iOS はビルドの前に止まる。Android はビルドの後に Play の API で拒否される）
   - **番号を上げてマージし直す**: 両方とも新しい番号で上がる

### バージョン

| OS | 置き場所 | 値 |
|---|---|---|
| Android | `androidApp/build.gradle.kts` | `versionName = "…"` / `versionCode = …` |
| iOS | `iosApp/Configuration/Config.xcconfig` | `MARKETING_VERSION=…` / `CURRENT_PROJECT_VERSION=…` |

- `/seabat-skills:increment-app-version` で両方を同じ値に上げる。Android・iOS のどちらの lane も、両者が一致しないとビルドの前に止まる
  （リリースノートのファイル名を共有するため）
- lane は上の書式をそのまま読み取っている。置き場所や書式を変えたら `fastlane/release_helpers.rb` も直す
  （普段のビルドは通るため、リリースの時に初めて失敗する）

### Bundle ID

- iOS の Bundle ID は `Config.xcconfig` の `PRODUCT_BUNDLE_IDENTIFIER=dev.seabat.cmp.pdfviewer$(TEAM_ID)`。
  リポジトリの `TEAM_ID` は空で、手元で別のチームで動かすときだけ値を入れる
- lane は `$(TEAM_ID)` を展開した値を `fastlane/Appfile` の `app_identifier`（`dev.seabat.cmp.pdfviewer`）と比べ、
  違えばビルドの前に止まる（`TEAM_ID` を入れたまま commit した場合に、別のアプリとして上げないため）
- Android の `applicationId` は `fastlane/Appfile` の `package_name` と一致させる

### リリースノート

`metadata/release-notes/<versionName>.md` の「`## App Store / Google Play 掲載文`」節の本文を、両方の lane が使う
（`/seabat-skills:create-pr-to-release` が作る書式）。ファイルがない・節がない・本文が空のときは、ビルドの前に止まる。

| 使い道 | 上限 | 超えたとき |
|---|---|---|
| Play の「リリースノート」（ja-JP） | 500 文字 | lane が止まる |
| TestFlight の「テスト内容」 | 4000 バイト（UTF-8。日本語は1文字が約3バイトで、約1300文字） | lane が止まる（fastlane は超えた分を黙って切り詰めるため） |

- 最初のリリースでは前回のノートがないため、`create-pr-to-release` に保存先を聞かれたら `metadata/release-notes/` と答える
- App Store の「新機能」（審査提出時の掲載情報）は自動では入れない。審査へ提出するときに同じ本文を手で貼る

### Ruby / fastlane

- Ruby は `.ruby-version`（3.4）、fastlane は `Gemfile`・`Gemfile.lock`（2.243.0）で固定している。
  CI は `ruby/setup-ruby` の `bundler-cache` で同じ版を使う。`Gemfile.lock` には Linux と macOS のプラットフォームを入れている
- lane から使う関数（リリースノート・バージョン・Bundle ID の読み取り、事前チェック）は `fastlane/release_helpers.rb` にある。
  Fastfile の DSL を含まないため、`bundle exec ruby` から直接読み込んで確かめられる

```bash
bundle install
bundle exec fastlane lanes   # android internal / ios internal が出る
cd fastlane && bundle exec ruby -e 'require_relative "release_helpers"; p ios_version, android_version, ios_bundle_identifier'
```

- Action の版: GitHub 公式（`actions/checkout`・`actions/setup-java`）はメジャーのタグ、第三者（`ruby/setup-ruby`）は
  コミット SHA で固定し、行末に版をコメントしている（同じジョブで Secrets を使うため、タグの付け替えによる改ざんを防ぐ）
- ワークフローを変えたら `actionlint` で検査する。`runs-on: xcode-27` は actionlint が知らないラベルのため、
  `.github/actionlint.yaml` で登録している

### 初回の動かし方

自動化のためだけに番号を消費しないよう、この仕組みは `develop` に入れておき、**次の実際のリリース**の `release/x.y.z` への
準備の PR のマージで動かす。`release/x.y.z` を作っただけでは走らない。マージ前に次を済ませておくこと。

1. 「Android」「iOS」の「初回だけ必要な設定」と、共通の「きっかけ・Environment・Ruleset」をすべて行う
2. iOS と Android のバージョンを、両ストアで未使用の同じ値に上げる（`increment-app-version`）
3. その versionName のノート `metadata/release-notes/<versionName>.md` を置く

---

## Android

### 全体の流れ

```
release/x.y.z へ PR をマージ
  └─ android-release.yml（ubuntu-latest、Environment: google-play、timeout 60 分）
       1. checkout / setup-java（temurin 21、cache: gradle）/ setup-ruby（bundler-cache）
       2. Secret ANDROID_UPLOAD_KEYSTORE_BASE64 を $RUNNER_TEMP/upload.jks に戻す（空なら失敗）
       3. bundle exec fastlane android internal
            ├─ 必須の環境変数（5 つ）を確認 → PLAY_SERVICE_ACCOUNT_JSON を Ruby 変数へ移して ENV.delete
            ├─ build.gradle.kts から versionName / versionCode を読み、Config.xcconfig のバージョンと一致するか確認
            ├─ ノートを fastlane/metadata/android/ja-JP/changelogs/<versionCode>.txt に書き出す（500 文字超なら失敗）
            ├─ ./gradlew :androidApp:bundleRelease（ANDROID_UPLOAD_* の環境変数でアップロード鍵の署名）
            └─ upload_to_play_store（track: internal / release_status: completed。掲載情報・画像は上げない）
       4. 後片付け（if: always()）: upload.jks を削除
  └─ 内部テスターに配信 → 実機で確認 → Play Console で製品版へ昇格（手動）
```

- 署名の処理は `androidApp/build.gradle.kts` の `signingConfigs`（4 つの環境変数がそろったときだけ有効）
- Play の JSON は Gradle を実行する前に環境変数から消す。Gradle の子プロセスは環境変数を受け継ぐため、残すとビルド中に動く
  第三者のプラグイン・KSP の処理系が署名鍵と JSON の両方を読める（両方そろうと悪意のあるビルドを Play へ上げられる）
- 掲載情報・画像・スクリーンショットは上げない（`skip_upload_metadata` 等）。Play Console で手入力している内容を上書きしないため
  （`supply` の既定は「上げる」）

### 初回だけ必要な設定

#### 1. Play Console：アプリの初回のリリース

Play で一度も公開していないアプリは、API からの最初のアップロードが拒否される場合がある。その場合は、最初の 1 回だけ
手元で署名した AAB（Android Studio の「Generate Signed App Bundle」。出力先 `androidApp/release/` は `.gitignore` 対象）を
Play Console の内部テストへ手で上げる。

#### 2. Google Cloud：サービスアカウント

1. Google Cloud コンソールでプロジェクトを選ぶ（または作る）
2. 「API とサービス」で **Google Play Android Developer API** を有効にする
3. 「IAM と管理」→「サービス アカウント」でサービスアカウントを作る（ロールの付与は不要）
4. そのサービスアカウントの「鍵」→「鍵を追加」→「JSON」で鍵を発行し、ダウンロードする

#### 3. Play Console：権限とテスター

1. 「ユーザーと権限」→「新しいユーザーを招待」で、サービスアカウントのメールアドレスを追加する
2. アプリの権限で `dev.seabat.cmp.pdfviewer` を選び、**テストトラックへのリリース**に必要な権限だけを付ける
3. 「テスト」→「内部テスト」→「テスター」でテスターのメーリングリストを設定する

#### 4. アップロード鍵

Play App Signing を使い、GitHub に置くのは**アップロード鍵**だけにする（漏れた場合は Play Console からリセットできる）。

⚠️ **先に、アップロード鍵とアプリ署名鍵が別の鍵であることを確かめる。** Play Console →「アプリの完全性」→「アプリの署名」で、
「アプリ署名鍵の証明書」と「アップロード鍵の証明書」の SHA-1 を比べる。同じだと、その鍵が漏れたときに正規版の更新として
通用するアプリを作られてしまう。同じだったら、GitHub に置く前にアップロード鍵の再設定を申請し、新しい鍵を作る。

#### 5. GitHub：Environment・Secrets

Environment `google-play` を作り、共通の「Secrets の一覧」の `google-play` の 5 つを Environment secrets に登録する。

### 初回の実行後に確認すること

- Play Console の内部テストにその versionCode のリリースができ、リリースノートが入っている
- 内部テスターの端末で Play からインストールでき、起動できる

### 鍵が漏れたとき

1. Google Cloud でサービスアカウントの鍵を無効にする（すぐに効く）。新しい鍵を発行して Secret を差し替える
2. Play Console でアップロード鍵の再設定を申請する（承認まで数日かかる）
3. GitHub の Secrets を差し替える

### 失敗したとき

| 症状 | 原因と対処 |
|---|---|
| `Secret … が設定されていません` / `環境変数が設定されていません: …` | Environment `google-play` の Secrets を確認する。`release/*` 以外のブランチでは Secrets は読めない |
| `Branch "…" is not allowed to deploy to google-play` | Environment の Deployment branches に `release/*` があるか確認する |
| `iOS と Android のバージョンが一致していません` | `increment-app-version` で両方を同じ値にしてマージし直す |
| `リリースノートがありません` / `節がありません` / `節が空です` / `上限 500 文字を超えています` | `metadata/release-notes/<versionName>.md` を追加・修正して、もう一度 `release/x.y.z` へマージする |
| `APK specifies a version code that has already been used` 等 | versionCode の上げ忘れ。`increment-app-version` で上げて `release/x.y.z` へマージし直す |
| 認証・権限のエラー（`403` 等） | Play Console でサービスアカウントの権限、Google Cloud で API の有効化を確認する |
| 一時的なエラー | Actions 画面の「Re-run jobs」で同じコミットを再実行する |

### 手元から実行する場合

⚠️ 内部テストへ実際にアップロードされ、versionCode を消費する。

```bash
bundle install
export PLAY_SERVICE_ACCOUNT_JSON="$(cat path/to/service-account.json)"
export ANDROID_UPLOAD_KEYSTORE_PATH=path/to/upload-keystore.jks
export ANDROID_UPLOAD_KEYSTORE_PASSWORD=...
export ANDROID_UPLOAD_KEY_ALIAS=...
export ANDROID_UPLOAD_KEY_PASSWORD=...
bundle exec fastlane android internal
```

---

## iOS

### 全体の流れ

```
release/x.y.z へ PR をマージ
  └─ ios-release.yml（xcode-27 ランナー、Environment: app-store-connect、timeout 150 分）
       1. checkout
       2. .xcode-version（27.2）の Xcode を xcode-select（なければ失敗）
       3. setup-java（cache: gradle）/ setup-ruby（bundler-cache）
       4. 署名の材料を復元: 一時キーチェーン（パスワードは毎回ランダム）に .p12 を入れ、プロファイルをインストールし、
          名前・UUID を GITHUB_ENV に出す（IOS_PROFILE_NAME / IOS_PROFILE_UUID。秘密ではない）
       5. bundle exec fastlane ios internal
            ├─ 必須の環境変数（4 つ）を確認 → ASC_* を Ruby 変数へ移して ENV.delete
            ├─ Config.xcconfig のバージョンが Android と一致するか確認
            ├─ Config.xcconfig の Bundle ID が Appfile と一致するか確認
            ├─ リリースノートを読む（4000 バイト超なら失敗）
            ├─ app_store_connect_api_key（キーはメモリ上だけ）
            ├─ latest_testflight_build_number と比べ、大きくなければ失敗（ビルドの前）
            ├─ update_code_signing_settings（作業コピーの Release だけ Manual / Apple Distribution に）
            │    └─ build_app（Release / app-store / export_options でプロファイル指定）
            │       （終了後、失敗時も pbxproj を元の内容へ戻す）
            └─ upload_to_testflight（テスト内容 / groups: [Internal Testers] / distribute_external: false /
               submit_beta_review: false、処理の完了を最大 45 分待つ）
       6. 後片付け（if: always()）: キーチェーン・プロファイル・.p12 を削除
  └─ 内部テスターに配信 → 実機で確認 → App Store Connect で審査へ提出（手動）
```

- 署名: リポジトリの `project.pbxproj` は Automatic / Apple Development のまま。lane がランナー上の作業コピーの
  Release 構成だけを手動署名に切り替え、ビルド後に元の内容へ戻す（手元の開発の署名を壊さない）
- API キーは Gradle を含むビルドの前に環境変数から消す。Xcode の Run Script が
  `./gradlew :shared-ui:embedAndSignAppleFrameworkForXcode` を呼び、環境変数が Gradle に受け継がれるため
- 証明書のパスワードは「署名の材料を復元」のステップにだけ渡し、fastlane・xcodebuild には渡さない
- 輸出コンプライアンス: `iosApp/iosApp/Info.plist` に `ITSAppUsesNonExemptEncryption = NO`（独自の暗号を使っていない）を
  設定している。未設定だと、ビルドごとに App Store Connect で質問に答えるまで配信されない。申告の内容が変わる機能
  （独自の暗号・暗号化通信のライブラリ等）を足したら見直す
- スキーム: リポジトリに共有スキーム（`xcshareddata/xcschemes/`）はない。新しく clone した作業コピーでも、
  xcodebuild がスキーム `iosApp` を自動で作るため、CI でそのまま使える
- ビルドの出力（ipa・dSYM・DerivedData）は `fastlane/build/`（`.gitignore` 対象）

### 時間の上限

ジョブ（`ios-release.yml` の `timeout-minutes: 150`）と、TestFlight の処理待ち（`fastlane/Fastfile` の
`TESTFLIGHT_PROCESSING_TIMEOUT_SECONDS` = 45 分）の2段にしている。

- fastlane の `upload_to_testflight` の処理待ちは既定で上限がない。上限がないと、App Store Connect の処理が長引いたときに
  ジョブの `timeout-minutes` で強制終了され、ログから原因が分かりにくい。lane で先に打ち切れば
  `BuildWatcher exceeded the '2700' seconds` と理由が出る
- ジョブの 150 分は、キャッシュなし（Gradle 以外）のフルビルド（Kotlin/Native のコンパイルを含む）、アップロード、
  処理待ち（最大 45 分）、配信を見込んだ値。macOS ランナーの費用の上限でもある。初回の実行時間を記録して見直す

### 初回だけ必要な設定

#### 1. Apple Developer：配布用証明書（Apple Distribution）

1. Keychain Access の「証明書アシスタント」→「認証局に証明書を要求」で CSR を作る
2. [Certificates](https://developer.apple.com/account/resources/certificates/list) で **Apple Distribution** を作り、CSR を上げてダウンロードする
3. ダウンロードした `.cer` を開いてキーチェーンに入れ、秘密鍵と一緒に `.p12` に書き出す（パスワードを付ける）

#### 2. Apple Developer：App Store 用プロファイル

1. [Profiles](https://developer.apple.com/account/resources/profiles/list) で **App Store Connect**（Distribution）のプロファイルを作る
2. App ID は `dev.seabat.cmp.pdfviewer`、証明書は手順 1 のものを選ぶ
3. ダウンロードした `.mobileprovision` を Base64 にする（プロファイルの名前と UUID はワークフローが中身から読むため、Secret にしない）

#### 3. App Store Connect：API キー

1. 「ユーザーとアクセス」→「統合」→「App Store Connect API」→「チームキー」で、**App Manager** ロールのキーを作る（Admin は不要）
2. Issuer ID・Key ID を控え、`.p8` をダウンロードする（ダウンロードは1回だけ）

#### 4. App Store Connect：内部テストグループ

⚠️ **配信先のグループ名は仮の値 `Internal Testers` にしている。** TestFlight で内部テストグループを作り（またはある
グループを使い）、`fastlane/Fastfile` の `TESTFLIGHT_INTERNAL_GROUP` をそのグループの名前と一致させる。
一致しないと、ジョブが成功してもビルドはどのグループにも配信されない。

グループの **「自動配信」（Automatic Distribution）はオフにする**。配信は lane の `upload_to_testflight(groups:)` が行うため、
オンのままだと Apple 側の自動追加と重なり、アップロード後にエラーになるおそれがある（アップロード後の失敗は再実行で回復できない）。

#### 5. GitHub：Environment・Secrets

Environment `app-store-connect` を作り、共通の「Secrets の一覧」の `app-store-connect` の 6 つを Environment secrets に登録する。

#### 6. Xcode のバージョンとランナー

`.xcode-version` は `27.2`（手元で Archive しているのと同じ版）。ランナーの既定の Xcode は 27.1 のため、ワークフローが
`/Applications/Xcode_27.2.app` を選ぶ。`runs-on: xcode-27` は actions/runner-images の Xcode 27 イメージ（arm64）で、
イメージの Xcode の一覧は actions/runner-images の `images/macos/xcode-27-arm64-Readme.md` にある。
手元の Xcode を上げたら `.xcode-version` とランナーのラベルを見直す。

### 初回の実行後に確認すること

- App Store Connect にそのバージョン・ビルド番号のビルドが上がり、内部テストグループに配信されている
- TestFlight のそのビルドの「テスト内容」にリリースノートの掲載文が入っている
- そのビルドが「輸出コンプライアンス情報がありません」で止まっていない
- 内部テスターの iPhone で TestFlight からインストールでき、起動できる
- ジョブのログで「署名の材料を削除」が実行されている
- ビルドにかかった時間を記録し、`timeout-minutes` を見直す

### 証明書・プロファイルの期限が切れたとき

配布用証明書とプロファイルの期限は1年。切れるとビルドの署名で失敗する。

1. 手順 1 で配布用証明書を作り直し、`.p12` を書き出す
2. **証明書を作り直したら、プロファイルも作り直す**（プロファイルは証明書に結びついているため）
3. Secrets `IOS_DIST_CERT_P12_BASE64` / `IOS_DIST_CERT_PASSWORD` / `IOS_PROVISIONING_PROFILE_BASE64` を差し替える

公開中のアプリには影響しない（期限切れは新しいビルドの署名だけに効く）。

### 鍵が漏れたとき

1. App Store Connect で API キーを取り消し、作り直して `ASC_*` の Secrets を差し替える
2. Apple Developer で配布用証明書を取り消して作り直し、プロファイルも作り直して Secrets を差し替える
   （証明書を取り消しても、公開中のアプリには影響しない）

### 失敗したとき

| 症状 | 原因と対処 |
|---|---|
| `Secret … が設定されていません` / `環境変数が設定されていません: …` | Environment `app-store-connect` の Secrets を確認する。`IOS_PROFILE_NAME` が空なら「署名の材料を復元」のステップのログを見る |
| `Branch "…" is not allowed to deploy to app-store-connect` | Environment の Deployment branches に `release/*` があるか確認する |
| `/Applications/Xcode_<版>.app がランナーにありません` | ランナーのイメージから Xcode が消えた。actions/runner-images の一覧を見て `.xcode-version` かランナーのラベルを直す |
| `iOS と Android のバージョンが一致していません` | `increment-app-version` で両方を同じ値にしてマージし直す |
| `iOS の Bundle ID が上げる先と一致していません` | `Config.xcconfig` の `TEAM_ID` を空に戻してマージし直す |
| `リリースノートがありません` / `節がありません` / `節が空です` / `TestFlight の上限 4000 バイトを超えています` | `metadata/release-notes/<versionName>.md` を追加・修正して、もう一度 `release/x.y.z` へマージする |
| `TestFlight に同じ番号が既にある、またはより大きい番号があります` | 前の実行でアップロードまで済んでいるなら、**再実行では回復しない**。App Store Connect の TestFlight で、そのビルドの「テスト内容」にノートを入れ、内部テストグループに手で追加する。番号を上げ忘れた場合もこの症状になる（ビルドの前に止まり、ストアは変わらない）。新しく上げるなら番号を上げてマージし直す |
| アップロードで拒否される（`ITMS-90186` / `ITMS-90062` 等。そのバージョンが公開済み） | ビルド前のチェックは同じバージョン内の番号しか見ない。`increment-app-version` で**バージョン（MARKETING_VERSION）も**上げ、そのバージョンのノートを置いてマージし直す |
| 署名のエラー（`No profile for team …` / `doesn't include signing certificate …` 等） | 証明書とプロファイルの組が合っていない、または期限切れ。「証明書・プロファイルの期限が切れたとき」の手順で作り直す |
| 処理の失敗・待ちのタイムアウト（`BuildWatcher exceeded the '2700' seconds`、ジョブの 150 分での打ち切り） | App Store Connect の TestFlight でビルドの状態を見る。アップロード済みなら上の「同じ番号が既にある」と同じく手で配信する |
| ジョブは成功したのに、内部テスターに配信されない | `TESTFLIGHT_INTERNAL_GROUP` と App Store Connect の内部テストグループの名前が一致しているか確認する。直したら、そのビルドは手でグループに追加する |
| 認証・権限のエラー（`401` / `403`） | API キーのロール（App Manager）と、`ASC_*` の Secrets を確認する |

### 手元から実行する場合

⚠️ App Store Connect へ実際にアップロードされ、ビルド番号を消費する。

1. キーチェーンに配布用証明書（Apple Distribution）と秘密鍵を入れる
2. App Store 用プロファイルをインストールする（ダブルクリック、または `~/Library/Developer/Xcode/UserData/Provisioning Profiles/` に置く）
3. 環境変数を設定して実行する

```bash
bundle install
export ASC_KEY_ID=...
export ASC_ISSUER_ID=...
export ASC_KEY_P8="$(cat path/to/AuthKey_XXXX.p8)"
export IOS_PROFILE_NAME="<プロファイルの名前>"
bundle exec fastlane ios internal
```

lane は終了時に `project.pbxproj` を元の内容へ戻すため、手元の署名設定（Automatic）は変わらない。
