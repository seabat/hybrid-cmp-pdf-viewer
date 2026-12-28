# インフォメーション画面へのオープンソースライセンス一覧の追加 設計ドキュメント

- 起点ブランチ: `develop`
- 対象: Android・iOS の両方

> 4〜7 節は、8 節の未決事項がすべて**推奨案**で決まった場合の設計。承認時に別の案が選ばれたら、該当箇所を直す。

## 1. 目的・背景

アプリは Koin・Compose Multiplatform・AndroidX・kotlinx.coroutines などのオープンソースを同梱して配布している。
Apache-2.0 などのライセンスは、配布物に著作権表示とライセンス文を含めることを求めるため、
アプリ内から利用者が確認できる一覧を置く。置き場所は、バージョン・プライバシーポリシーが並ぶインフォメーション画面とする。

## 2. スコープ / スコープ外

### スコープ

- インフォメーション画面に「オープンソースライセンス」の行を追加する（「プライバシーポリシー」の下）
- 行のタップで、同梱しているライブラリの一覧（名前・版・ライセンス名）を表示する新しい画面へ遷移する
- 一覧の各ライブラリをタップすると、そのライセンス本文を表示する
- 一覧の元データ（ライブラリ定義の JSON）をビルド設定から生成する仕組みを入れる
- Android・iOS の両方で同じ画面（Compose Multiplatform で共有）を表示する
- Android の compileSdk を 36 → 37 に上げる（`gradle/libs.versions.toml` の `android-compileSdk`。shared-ui・shared-domain・shared-data・androidApp の4モジュールがこの値を参照しているため、1か所の変更で全モジュールが 37 になる）。
  AboutLibraries 15.1.1 の AAR と、その推移的依存で上がる androidx.core が compileSdk 37 以上を求めるため（11 節「実装中の判断」で A に決定）
- androidx.core / core-ktx が推移的に 1.18.0 → 1.19.0 に上がることを受け入れる（AboutLibraries 15.1.1 の依存解決の結果。版を指定して上げるのではない）
  - `gradle/libs.versions.toml` の `androidx-core = "1.18.0"` は**変えない**。このバージョンを参照するライブラリ `androidx-core-ktx` はどのモジュールの `build.gradle.kts` からも使われておらず（`libs.androidx.core.ktx` の参照なし）、値を変えてもビルドに効かないため。
    実際に使われる版は依存解決で決まる（確かめ方: `./gradlew :androidApp:dependencies --configuration debugRuntimeClasspath | grep androidx.core:core`）。未使用のカタログ項目の整理はスコープ外とする
- targetSdk は**変えない**（36 のまま）。実行時の挙動（OS の新しい制約への対応）は targetSdk で決まり、compileSdk はコンパイルに使う SDK の版だけを変える
- Kotlin を 2.3.20 → **2.4.21** に上げ、Kotlin の版に連動して上げる必要があるプラグインだけを上げる（11 節「実装中の判断（2回目）」で A に決定。版と根拠は 4.0 節）
  - KSP 2.3.2 → 2.3.16、SKIE 0.10.12 → 0.10.16
  - Kotlin の版を参照しているもの（Kotlin Multiplatform プラグイン・Compose Compiler プラグイン・`kotlin-test`・`kotlin-test-junit`）は `libs.versions.toml` の `kotlin` の1か所で一緒に上がる
  - AboutLibraries 15.1.1 が推移的に求める kotlin-stdlib 2.4.10 は、Kotlin 2.4.21 の stdlib（2.4.21）で満たされる

### スコープ外

- アプリ自身のライセンス表記（著作権表示）の追加
- バージョン行の生体認証・プライバシーポリシー行の挙動の変更
- 上の compileSdk・androidx.core・Kotlin と連動プラグイン（KSP・SKIE）以外の既存依存ライブラリの版の更新。次は**上げない**（4.0 節で Kotlin 2.4.21 と組み合わせられることを確認済み）:
  Compose Multiplatform 1.11.1、AGP 9.2.1、Gradle 9.4.1、skydoves navgraph 0.2.0、ktlint Gradle プラグイン 14.2.0、Koin・kotlinx.coroutines・AndroidX の各ライブラリ、targetSdk
- Kotlin 2.4 の新しい言語機能・標準ライブラリの API を既存コードに使うこと、Kotlin 2.4 で増えた警告の解消（エラーで止まるもの以外）
- SKIE の版をバージョンカタログ（`libs.versions.toml`）へ移すこと（今の `shared-ui/build.gradle.kts` の直書きのまま版だけを変える）
- `gradle/libs.versions.toml` の未使用項目（`androidx-core-ktx` など）の整理
- プライバシーポリシー（Notion）の文面の変更（8 節 未決-5 で必要と判断された場合も、Notion 側の編集はアプリの変更とは別作業）
- ライセンスの法的な適合性の審査（どのライセンスが許されるかの制限 = AboutLibraries の strictMode は入れない）

## 3. 受け入れ条件

| ID | 受け入れ条件 | 検証 |
|---|---|---|
| AC-1 | インフォメーション画面に、上から「バージョン」「プライバシーポリシー」「オープンソースライセンス」の3行が並び、「オープンソースライセンス」の行の右端に「›」が表示される | [端末] |
| AC-2 | 「オープンソースライセンス」の行をタップすると、見出しが「オープンソースライセンス」で、左上に戻るボタンのある画面に遷移する | [端末] |
| AC-3 | ライセンス一覧画面に、アプリが同梱しているライブラリ（少なくとも Koin、Compose Multiplatform、kotlinx.coroutines、AndroidX Lifecycle を含む）が、名前・版・ライセンス名とともに表示される | [端末] |
| AC-4 | 一覧のライブラリをタップすると、そのライブラリのライセンス本文が表示され、閉じると一覧に戻る | [端末] |
| AC-5 | ライセンス一覧画面の戻るボタン（Android は端末の戻る操作も）で、インフォメーション画面に戻る | [端末] |
| AC-6 | インフォメーション画面の「バージョン」行のタップで生体認証が始まり、「プライバシーポリシー」行のタップで標準ブラウザが開く（既存の挙動が変わらない） | [端末] |
| AC-7 | ライセンス一覧画面を開いても、アプリ自身は通信を行わない（Android のマージ後の AndroidManifest に `android.permission.INTERNET` が含まれない。機内モードでも一覧と本文が表示される） | [端末] |
| AC-8 | 上の AC-1〜AC-5・AC-7 は、Android と iOS の両方で同じ結果になる | [端末] |
| AC-9 | Android と iOS の両方で、既存の機能が今までどおり動く: トップ画面に追加済みの PDF 一覧が表示される、一覧の PDF をタップするとビューアに PDF のページが表示される、他アプリから PDF を共有するとトップ画面の一覧に追加される | [端末] |

- compileSdk 36→37・androidx.core 1.19.0 をスコープに加えたが（2 節）、受け入れ条件は変えない。理由: targetSdk を変えないため利用者から見える挙動は変わらず、
  新しく満たすべき条件が増えない。引き上げの確認はビルド・lint の成功（プロファイルの「コマンド」節。7 節「compileSdk の引き上げの確かめ方」）で行い、既存の挙動は AC-6 と 7 節の目視確認で見る
- AC-9 は Kotlin 2.4.21 への引き上げ（2 節）で追加した（実装中の判断（2回目）の後）。理由: compileSdk と違い、Kotlin の引き上げは実行されるコードそのもの（Android の kotlin-stdlib、
  iOS の Kotlin/Native ランタイムと GC の既定、Compose Compiler の生成コード、SKIE が作る Swift 向けの API）を変え、ライセンス画面と無関係な全画面に効く。
  プロファイルのリグレッションテストは `しない` のため、既存機能の確認を受け入れ条件として必須にする。確かめる機能は、アプリの主機能（PDF の一覧・表示・共有受け取り）に絞る
- [単体] の条件はない。今回追加するのは UI 層の Composable と画面遷移・ビルド設定だけで、プロファイルの「必ず書く層」（UseCase・Repository・ViewModel）を追加・変更しないため（プロファイル「単体テスト」節: UI は書かない層）

## 4. 変更方針

### 4.0 Kotlin 2.4 への引き上げと実装の順序

AboutLibraries v15 は全版が Kotlin 2.4 製で、iOS 向け klib（ABI 2.4.0）を Kotlin 2.3.20 では読めない（11 節「実装中の判断（2回目）」）。
Kotlin を上げ、Kotlin の版に連動するものだけを合わせて上げる。

**採用する版**（2026-12-28 に Maven Central・各プロジェクトのリリースノートで確認）

| 対象 | 今の版 | 新しい版 | 根拠 |
|---|---|---|---|
| Kotlin（`kotlin`。Kotlin Multiplatform プラグイン・Compose Compiler プラグイン・kotlin-test が参照） | 2.3.20 | **2.4.21** | 2.4.x の最新の安定版（2.4.0 / 2.4.10 / 2.4.20 / 2.4.21）。klib の ABI 2.4.0 は 2.4.x のどの版でも読める（ABI の版が同じ）ため 2.4.10 以上は必須ではないが、(1) KMP 互換表で AGP 9.2.1・Gradle 9.4.1 が検証範囲に入るのは 2.4.20〜2.4.21 だけ（2.4.0〜2.4.10 は AGP 9.1.0・Gradle 9.5.0 まで）、(2) 2.4.10 で Compose Compiler 2.4 の安定性推論の不具合（b/522127447: stable だったクラスが runtime/Uncertain になる）が直っている、(3) AboutLibraries が求める kotlin-stdlib 2.4.10 以上の版になり、コンパイラより新しい stdlib が混ざらない。2.5.0 も安定版だが、ユーザーの決定は「2.4」のため使わない。https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html 、https://github.com/JetBrains/kotlin/releases/tag/v2.4.10 、https://github.com/JetBrains/kotlin/releases/tag/v2.4.21 |
| Compose Compiler プラグイン（`org.jetbrains.kotlin.plugin.compose`） | 2.3.20 | 2.4.21 | Kotlin と同じ版でなければならない（`version.ref = "kotlin"` のため自動で上がる）。https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html |
| Compose Multiplatform | 1.11.1 | **1.11.1（変えない）** | 互換表の条件は「Kotlin 2.1.0 以上」「Compose Compiler プラグインを Kotlin と同じ版で適用」のみで、2.4.21 で満たす。AboutLibraries 15.1.1 の対応 Compose も 1.11.x。同上の URL |
| KSP | 2.3.2 | **2.3.16** | KSP 2.3.0 以降は Kotlin の版から独立。ただし Kotlin 2.4.0 の「モジュール名の統一（`{group}:{project_name}`）」で生成に失敗する不具合（google/ksp#2964）が 2.3.10 で直っており、2.3.2 では起こりうる。2.3.10 以上のうち最新の 2.3.16 を使う（2.3.13 には並行実行の不具合があり 2.3.14 で修正。2.3.16 は AGP の組み込み Kotlin で起きる暗黙のタスク依存のエラーの修正 #3328 を含み、組み込み Kotlin を使う androidApp に当たる）。KSP 2.3.10 以降は `ksp.allow.all.target.configuration` の既定が false になり、共通の `ksp` 設定に処理系を足す navgraph 0.2.0 が設定の段階で失敗するため、ルートの `gradle.properties` に `ksp.allow.all.target.configuration=true` を足す（11 節「実装中の判断（3回目）」の答え A。navgraph がターゲット別の設定に対応したら外せる）。https://github.com/google/ksp/releases |
| SKIE（`co.touchlab.skie`。`shared-ui/build.gradle.kts` に直書き） | 0.10.12 | **0.10.16** | SKIE は Kotlin の版ごとに対応する。0.10.12 の対応は Kotlin 2.3.21 まで、0.10.13 で 2.4.0、0.10.14 で 2.4.10、0.10.15 で 2.4.20、**0.10.16 で 2.4.21** に対応。0.10.17（2026-12-15 公開）はリリースノート未公開のため使わない。https://skie.touchlab.co/changelog/0.10.16 、https://github.com/touchlab/SKIE/releases |
| skydoves navgraph | 0.2.0 | **0.2.0（変えない）** | Gradle プラグインは KSP の設定（`kspCommonMainMetadata` / `kspAndroid` 等）を追加するだけで Kotlin の版を求めない。注釈ライブラリは Kotlin 2.3.21 製で、新しいコンパイラ（2.4.21）は古い klib を読める。処理系は KSP2 上で動く。https://repo1.maven.org/maven2/com/github/skydoves/compose-nav-graph-annotations/0.2.0/ |
| ktlint Gradle プラグイン | 14.2.0 | **14.2.0（変えない）** | 15.0.0 の「Kotlin 2.4.0 support」は「変更不要。テストを更新しただけ」と明記されており、14.2.0 のまま使える。15.x は大きい版の更新でスコープ外。https://github.com/JLLeitschuh/ktlint-gradle/releases/tag/v15.0.0 |
| AGP | 9.2.1 | **9.2.1（変えない）** | Kotlin 2.4.20〜2.4.21 の検証範囲（AGP 8.5.2〜9.3.1）に入る。androidApp は AGP の組み込み Kotlin を使っており、ルートの `plugins { }` で Kotlin のプラグイン（`kotlinMultiplatform` / `composeCompiler`）を宣言しているため、組み込み Kotlin も 2.4.21 にそろう。https://developer.android.com/build/migrate-to-built-in-kotlin |
| Gradle | 9.4.1 | **9.4.1（変えない）** | Kotlin 2.4.20〜2.4.21 の検証範囲（7.6.3〜9.7.0）に入る。KSP 2.3.15 以降の下限（Gradle 8.13・KGP 2.2.10）も満たす |
| Xcode（この Mac は 27.2） | — | 変えない | Kotlin 2.4.20〜2.4.21 の検証済みは Xcode 26.4。今の Kotlin 2.3.20（検証済み 26.0）でも 27.2 でビルドできており、検証範囲外であることは今と同じ。iOS の最小対応 OS の既定が 14→15 に上がるが、アプリの `IPHONEOS_DEPLOYMENT_TARGET` は 18.2 のため影響しない |

- `libs.versions.toml` の `kotlin` を参照する他の項目（`kotlin-test`・`kotlin-testJunit`・`composeCompiler`・`kotlinMultiplatform`）は自動で 2.4.21 になる。Koin 4.2.1・kotlinx.coroutines 1.11.0・AndroidX Lifecycle 2.10.0 などの
  ライブラリは古い Kotlin で作られた klib / jar で、新しいコンパイラから読めるため上げない
- 上の表で「変えない」としたものが、実装で Kotlin 2.4.21 と組み合わせられないと分かった場合は、版を上げずに実装を止めて呼び出し元に返す（7 節「止めて返す条件」）

**実装の順序**（commit を分け、Kotlin の引き上げの影響と AboutLibraries の影響を切り分ける）

| 順 | 内容 | 終わりの条件 | commit |
|---|---|---|---|
| 0 | 作業ツリーに残っている AboutLibraries の変更を退避する。`git stash push -u -m "aboutlibraries-wip" -- gradle/libs.versions.toml build.gradle.kts shared-ui/build.gradle.kts config/ shared-ui/src/commonMain/composeResources/files/`（**設計書 `docs/design/add-oss-licenses.md` は対象に含めない**。設計書は commit しない） | `git status` で上の5つが消え、設計書だけが変更として残る | なし |
| 1 | Kotlin 2.4.21・KSP 2.3.16・SKIE 0.10.16 だけを上げる（`libs.versions.toml` の `kotlin` / `ksp`、`shared-ui/build.gradle.kts` の SKIE の版）。あわせてルートの `gradle.properties` に `ksp.allow.all.target.configuration=true` を理由のコメント付きで足す（11 節「実装中の判断（3回目）」）。AboutLibraries は入れない | 7 節「Kotlin 2.4 の引き上げの確かめ方」のうち「順 1 で行う」行がすべて合格（Android・iOS のビルド、`./gradlew allTests`、lint） | 「Kotlin を 2.4.21 に上げる」（KSP・SKIE・`gradle.properties` の KSP の設定を含む。AboutLibraries とは別の commit） |
| 2 | 退避を戻し（`git stash pop`）、AboutLibraries の導入を仕上げる。`libs.versions.toml` と `shared-ui/build.gradle.kts` は順 1 の変更と近い行にあるため衝突しうる。衝突したら両方の変更を残す（`kotlin` / `ksp` / SKIE は新しい版、`aboutLibraries` の追加行も残す）。JSON は Kotlin の版が変わり中身（kotlin-stdlib 等の版）が古いため、`./gradlew :shared-ui:exportLibraryDefinitions` で作り直す | Android・iOS のビルドが通る（`:shared-ui:compileKotlinIosArm64` を含む）。JSON に Kotlin 2.4.21 の stdlib が入っている | AboutLibraries の導入（ビルド設定・追加定義・JSON） |
| 3 | ライセンス画面（4.3〜4.5 の OssLicenses 一式・`Screen.kt`・Android/iOS のナビゲーション） | ビルドが通る | 画面の追加 |
| 4 | インフォメーション画面の「オープンソースライセンス」行と遷移の受け渡し | ビルド・lint・単体テストが通る | インフォメーションの行の追加 |

- commit のまとまり・メッセージはプロファイルの「commit」節（`seabat-skills:commit-changes`）に従う。上の「commit」列はまとまりの目安
- compileSdk 37 の commit（c3ab891）はそのまま残す（11 節の答え）

### 4.1 ライセンス一覧の作り方（未決-1 の推奨案）

[AboutLibraries](https://github.com/mikepenz/AboutLibraries)（mikepenz）を使う。Gradle プラグインがビルド時に依存ライブラリの POM からライブラリ名・版・ライセンスを集めて JSON に書き出し、
UI ライブラリ（`aboutlibraries-compose-m3`）がその JSON を読んで一覧とライセンス本文を表示する。iOS を含む KMP に対応している（README の対応プラットフォーム: Android, JVM desktop, iOS, native, JS, Wasm）。

**版の選び方**（README「Latest releases」の対応表より。2026-12 時点で確認）

| AboutLibraries | 対応 Compose | 備考 |
|---|---|---|
| 15.4.0-rc01 | 1.13.x | Kotlin 2.5。プレリリース |
| 15.3.0（最新安定版） | 1.12.x | Kotlin 2.4 / compileSdk 37 |
| **15.1.1（採用）** | **1.11.x** | Kotlin 2.4 / compileSdk 37。本プロジェクトの Compose Multiplatform 1.11.1 に合う最新版 |
| 14.1.0（不採用） | 1.10.x | compileSdk 36 でビルドできるが、`mergePlatformArtifacts` がなく `LibrariesContainer` の API も v15 と異なる |

- **15.1.1** を使い、あわせて compileSdk を 37 に上げる（確定。11 節「実装中の判断」）
  - 実装の最初の確認で、15.1.1 の AAR（`aboutlibraries-compose-m3-android` / `-compose-core-android` / `-core-android`）と、推移的に 1.19.0 になる androidx.core / core-ktx が
    `minCompileSdk` 37 を求め、compileSdk 36 では AGP の検査で `:androidApp:assembleDebug` が失敗すると分かった
  - ~~Kotlin は 2.3.20 のまま使う~~ → 実装で、v15 の iOS 向け klib（ABI 2.4.0）を Kotlin 2.3.20 が読めないと分かり、**Kotlin を 2.4.21 に上げる**（4.0 節。11 節「実装中の判断（2回目）」）。Compose Multiplatform は上げない
- 実装の順序: 4.0 節「実装の順序」に従う（compileSdk 37 は commit c3ab891 で済み。次に Kotlin と連動プラグイン、その後に AboutLibraries）
- API は v15 で変わっている（`LibrariesContainer` の引数が `badges` / `detailMode` などに変更。MIGRATION.md）。実装時は 15.1.1 の README・MIGRATION.md を context7（`/mikepenz/aboutlibraries`）で確認する

### 4.2 ビルド設定（shared-ui）

- `gradle/libs.versions.toml`
  - `android-compileSdk = "36"` を `"37"` に変える（4モジュール共通。`android-targetSdk = "36"` は変えない）
  - `aboutLibraries = "15.1.1"`、ライブラリ `aboutlibraries-core` / `aboutlibraries-compose-m3`、プラグイン `com.mikepenz.aboutlibraries.plugin` を追加する
  - `androidx-core = "1.18.0"` は変えない（2 節。未使用の項目で、実際の版は依存解決で 1.19.0 になる）
  - `kotlin = "2.3.20"` を `"2.4.21"`、`ksp = "2.3.2"` を `"2.3.16"` に変える（4.0 節の順 1。AboutLibraries の追加とは別の commit）。`composeMultiplatform`・`agp`・`navgraph`・`ktlint` は変えない
- `shared-ui/build.gradle.kts` の `id("co.touchlab.skie") version "0.10.12"` を `"0.10.16"` に変える（4.0 節の順 1。直書きのまま。カタログへ移さない）
- 各モジュールの `build.gradle.kts` の `compileSdk = libs.versions.android.compileSdk.get().toInt()` は変えない（カタログの値の変更だけで 37 になる）。
  AGP 9 の新しい書き方（`compileSdk { version = release(37) }`）への書き換えはしない
- ルート `build.gradle.kts` に `alias(libs.plugins.aboutLibraries) apply false` を追加する（既存のプラグインと同じ書き方）
- `shared-ui/build.gradle.kts`
  - プラグイン `com.mikepenz.aboutlibraries.plugin`（KMP 用の汎用プラグイン。Android 専用の `...plugin.android` は使わない）を適用する
  - `commonMain.dependencies` に `aboutlibraries-core`・`aboutlibraries-compose-m3` を追加する
  - `aboutLibraries { export { outputFile = file("src/commonMain/composeResources/files/aboutlibraries.json"); prettyPrint = true } }` を設定する
  - `library { duplicationMode = MERGE; duplicationRule = SIMPLE; mergePlatformArtifacts = true }` を設定し、`koin-core-iosarm64` のようなプラットフォーム別の成果物が重複して並ばないようにする
- JSON の生成（未決-4 の推奨案）: `./gradlew :shared-ui:exportLibraryDefinitions` を手で実行して生成し、`shared-ui/src/commonMain/composeResources/files/aboutlibraries.json` を commit する。
  ビルドには組み込まない（汎用プラグインは自動生成しない。README: "It will not automatically generate the meta-data"）
- `androidApp` だけが依存しているライブラリ（`androidx.biometric:biometric` とその推移的依存）は shared-ui の収集対象外になる。
  プラグインの `collect { configPath = file("../config/aboutlibraries") }` に置く追加定義（`libraries/*.json`）で手で補う（未決-3 の推奨案）。
  追加定義の要否と中身は、export 後の JSON と `./gradlew :androidApp:dependencies --configuration releaseRuntimeClasspath` の差分を見て実装時に決める

### 4.3 UI 層（shared-ui / commonMain）

新しい画面 `OssLicenses` を **方法C**（Scaffold を commonMain に置き、Screen を作らない）で追加する（未決-2 の推奨案）。
インフォメーション画面と違い、プラットフォーム固有の処理（生体認証のような）がないため、ボイラープレートの最も少ない方法C で足りる。

| ファイル | 内容 |
|---|---|
| `screen/osslicenses/OssLicensesHeader.kt` | `InformationHeader` と同じ形の TopAppBar。タイトル「オープンソースライセンス」・戻るボタン（`onNavigateBack`） |
| `screen/osslicenses/OssLicensesContent.kt` | `produceLibraries { Res.readBytes("files/aboutlibraries.json").decodeToString() }` で読み込み、`LibrariesContainer` で表示。背景は `AppColors.contentContainer` |
| `screen/osslicenses/OssLicensesScaffold.kt` | Scaffold（`containerColor = AppColors.contentContainer`）で Header + Content を包む。`@NavDestination(route = Screen.OssLicenses::class)` と `@NavPreview(route = Screen.OssLicenses::class, primary = true)` を付ける |

- 使う API は AboutLibraries **15.1.1**（確定）のもの。14.x の書き方（`LibrariesContainer` の旧引数）は使わない
- `LibrariesContainer` の表示: 名前・版・ライセンス名を出し（`badges` の author / version / license）、`funding`・`description` は出さない。ライセンス本文はライブラリのタップで表示する（実装で `detailMode = LibraryDetailMode.Dialog` にした。15.1.1 の既定 `Inline` は行の下に Source・Website などのリンクのチップを出し、「ライセンスを見る」もライセンスの URL があればブラウザを開くため、未決-5 の「リンクを出さない」と合わない。`Dialog` はライセンス本文と OK ボタンだけのダイアログを出す）
- 外部リンク（ライブラリの Web サイト・ライセンスの URL）: 未決-5 の推奨案に従い、リンクの操作（`actionMode` のチップ等）を表示しない設定にする。本文の表示に通信は要らない（JSON に本文が入っている）
- `navigation/Screen.kt` に `data object OssLicenses : Screen` を追加する
- `InformationContent.kt` に「オープンソースライセンス」の `InformationRow`（右に `KeyboardArrowRight`）をプライバシーポリシーの行の下に追加し、タップで `onNavigateToOssLicenses()` を呼ぶ。区切り線（`HorizontalDivider`）も既存と同じく行の下に置く
- `InformationContent` / `InformationScaffold` に `onNavigateToOssLicenses: () -> Unit = {}` を追加して受け渡す
- `composeResources/values/strings.xml` に `information_oss_licenses`（オープンソースライセンス）と `oss_licenses_header`（オープンソースライセンス）を追加する
- ViewModel は作らない。一覧の読み込みは AboutLibraries の `produceLibraries` が Composable 内で行い、画面の状態（選択中のライブラリ等）も `LibrariesContainer` が持つため（一般知識: 状態を持たない表示専用の画面に ViewModel を足すと、責務のない層が増えるだけ）

### 4.4 Android（androidApp）

- `NavigationApp.kt` に `composable("ossLicenses") { OssLicensesScaffold(onNavigateBack = { navController.popBackStack() }) }` を追加する
- インフォメーションの `composable("information")` で `InformationScreen` に `onNavigateToOssLicenses = { navController.navigate("ossLicenses") }` を渡す
- `screen/information/InformationScreen.kt` に `onNavigateToOssLicenses` 引数を追加して `InformationScaffold` へ渡し、`@NavEdge(to = Screen.OssLicenses::class, label = "toOssLicenses")` を付ける。プレビューは `onNavigateToOssLicenses = {}` を渡す

### 4.5 iOS（shared-ui/iosMain・iosApp）

- `viewcontroller/osslicenses/OssLicensesScaffoldViewController.kt`（iosMain）: `ComposeUIViewController { OssLicensesScaffold(onNavigateBack) }`
- `viewcontroller/information/InformationScaffoldViewController.kt`: 引数 `onNavigateToOssLicenses: () -> Unit` を追加して `InformationScaffold` へ渡す
- `iosApp/iosApp/Screen/OssLicenses/OssLicensesScreen.swift`: `OssLicensesScaffoldComposeView`（`UIViewControllerRepresentable`、`onNavigateBack` を受け取る）だけを定義する（方法C）
- `iosApp/iosApp/Screen/Information/InformationScreen.swift`: `InformationScaffoldComposeView` に `onNavigateToOssLicenses` を追加。`InformationScreen` に `@Binding var path: [Destination]` を追加し、`path.append(.ossLicenses)` で遷移する
- `iosApp/iosApp/NavigationView.swift`: `Destination` に `case ossLicenses` を追加。`case .information:` は `InformationScreen(path: $path)` に変え、`case .ossLicenses:` で `OssLicensesScaffoldComposeView(onNavigateBack: { path.removeLast() }).ignoresSafeArea().navigationBarHidden(true)` を置く
- 新しい Swift ファイルは `iosApp/iosApp/` 配下に置くだけでよい（`project.pbxproj` は同期フォルダ `PBXFileSystemSynchronizedRootGroup` を使っており、既存の `InformationScreen.swift` も個別には登録されていない）
- iOS には Swift Package・CocoaPods の依存がない（`project.pbxproj` に `XCRemoteSwiftPackageReference` / Pods なし）。iOS アプリが同梱するオープンソースは SharedUI フレームワーク（Kotlin の依存）に含まれるものだけなので、shared-ui から生成した一覧で足りる
  - SKIE（`co.touchlab.skie`、shared-ui に適用）が iOS フレームワークに入れる実行時ライブラリが一覧に出るかは、export 後の JSON で確認する。出ない場合は 4.2 の追加定義で補う

### 4.6 データの流れ

```
[ビルド前に手で実行]
./gradlew :shared-ui:exportLibraryDefinitions
   └─ shared-ui の依存（+ config/aboutlibraries の追加定義）→ composeResources/files/aboutlibraries.json（commit）

[実行時]
InformationContent「オープンソースライセンス」行
   └─ onNavigateToOssLicenses ─ Android: navController.navigate("ossLicenses")
                              └ iOS: path.append(.ossLicenses)
OssLicensesScaffold → OssLicensesContent
   └─ Res.readBytes("files/aboutlibraries.json")（アプリ内リソース。通信なし）→ LibrariesContainer
```

## 5. 変更予定ファイル

### 新規

- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/screen/osslicenses/OssLicensesHeader.kt`
- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/screen/osslicenses/OssLicensesContent.kt`
- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/screen/osslicenses/OssLicensesScaffold.kt`
- `shared-ui/src/iosMain/kotlin/dev/seabat/cmp/pdfviewer/viewcontroller/osslicenses/OssLicensesScaffoldViewController.kt`
- `shared-ui/src/commonMain/composeResources/files/aboutlibraries.json`（export で生成）
- `iosApp/iosApp/Screen/OssLicenses/OssLicensesScreen.swift`
- `config/aboutlibraries/libraries/*.json`（実装で3件: `androidx_biometric.json`・`co_touchlab_skie_runtime_kotlin.json`・`co_touchlab_skie_runtime_swift.json`。SKIE の2件は版を 0.10.16 にそろえた）

### 変更

- `gradle/libs.versions.toml`（`android-compileSdk` 36→37（commit c3ab891 で済み）、`kotlin` 2.3.20→2.4.21・`ksp` 2.3.2→2.3.16（4.0 節の順 1）、AboutLibraries の版・ライブラリ・プラグイン（順 2））
  - 各モジュールの `build.gradle.kts` の `compileSdk` の行は変えない。compileSdk の引き上げで既存コードに直しが要った場合（下の 7 節の確認で lint のエラーや新しい非推奨の警告が出た場合）は、
    直すファイルを実装の報告に書く（要件に不要な警告の解消はしない。エラーで止まるものだけ直す）
- `build.gradle.kts`（ルート。プラグインの `apply false`）
- `gradle.properties`（ルート。`ksp.allow.all.target.configuration=true` と理由のコメント（順 1）。11 節「実装中の判断（3回目）」）
- `shared-ui/build.gradle.kts`（SKIE の版 0.10.12→0.10.16（順 1）。プラグイン適用・依存追加・`aboutLibraries { }` 設定（順 2））
  - Kotlin 2.4 の引き上げで既存コード（Kotlin・Swift）に直しが要った場合（ビルドがエラーで止まる場合のみ）は、直すファイルを実装の報告に書く。直しが大きい場合は 7 節「止めて返す条件」に従う
- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/navigation/Screen.kt`
- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/screen/information/InformationContent.kt`
- `shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/screen/information/InformationScaffold.kt`
- `shared-ui/src/commonMain/composeResources/values/strings.xml`
- `shared-ui/src/iosMain/kotlin/dev/seabat/cmp/pdfviewer/viewcontroller/information/InformationScaffoldViewController.kt`
- `androidApp/src/main/kotlin/dev/seabat/cmp/pdfviewer/NavigationApp.kt`
- `androidApp/src/main/kotlin/dev/seabat/cmp/pdfviewer/screen/information/InformationScreen.kt`
- `iosApp/iosApp/Screen/Information/InformationScreen.swift`
- `iosApp/iosApp/NavigationView.swift`
- `.claude/seabat-skills/operate-ios-app/recipe.md`（インフォメーション画面の行の並びに「オープンソースライセンス」を加える。テスト担当が直接更新してよい区分）

### 削除

- なし

## 6. 適用するルール

| 判断 | 根拠 |
|---|---|
| 新しい画面を方法C で作る（commonMain に Header・Content・Scaffold、androidMain に Screen なし、iosMain に ScaffoldViewController、Swift は ScaffoldComposeView のみ） | `screen-addition.md`「方法C」（SC-1・SC-2） |
| `NavigationApp.kt` に route、`NavigationView.swift` に `Destination` と `navigationDestination` の分岐を追加 | `screen-addition.md`「ナビゲーションの更新」（SC-3） |
| iOS は `dismiss()` を使わず `path.removeLast()` を渡し、`.ignoresSafeArea()`・`.navigationBarHidden(true)` を `navigationDestination` 側に付ける | `screen-addition.md`（SC-4） |
| `Screen.kt` に `OssLicenses` を追加し、Scaffold に `@NavDestination` と `@NavPreview(primary = true)`、遷移元の `InformationScreen` に `@NavEdge` | `screen-addition.md`「Compose Navigation Graph アノテーション」（SC-6・SC-7） |
| `@Preview` は `androidx.compose.ui.tooling.preview.Preview` を import | `screen-addition.md`（SC-8） |
| 遷移元（インフォメーション画面）の Content → Scaffold → ViewController → Swift の ComposeView へ `onNavigateToOssLicenses` を通す | `screen-addition.md`「遷移元ヘッダーの更新」の考え方を Content の行に当てはめる（ルールはヘッダーのアイコンを想定。行からの遷移は一般知識で同じ形にそろえる） |
| iOS の `InformationScreen` に `path` の Binding を渡して遷移する | 一般知識: 方法B の画面から先へ遷移する前例がない。`TopScreen(path: $path, …)` が同じ形で遷移しているため、それに合わせる |
| ライセンス情報の生成に AboutLibraries を使う | 一般知識（未決-1） |
| ViewModel・UseCase を作らない | 一般知識: 表示専用で状態を持たない（`usecase-addition.md` の対象にならない） |
| `BuildConfig` は使わない | `android-buildconfig.md` は対象外（`build.gradle.kts` を変えるが BuildConfig を使わないため、BC-1〜3 は該当なし） |
| compileSdk は `libs.versions.toml` の値だけを 37 に変え、targetSdk・AGP・`androidx-core` の項目は変えない | 一般知識: 必要最小限の版の変更にとどめる（11 節「実装中の判断」の答え A の範囲） |
| Kotlin は 2.4.21、連動して上げるのは KSP・SKIE だけ。Compose Multiplatform・AGP・Gradle・navgraph・ktlint は変えない | 一般知識: 一次情報（KMP 互換表・CMP 互換表・SKIE / KSP / ktlint-gradle のリリースノート。4.0 節の表）で、上げないと組み合わせられないものだけを上げる（11 節「実装中の判断（2回目）」の答え A の範囲） |
| Kotlin の引き上げを AboutLibraries の導入と別の commit にする | 一般知識: 不具合が出たときにどちらが原因か切り分け、必要なら片方だけを戻せるようにする |
| 既存機能の確認を AC-9 として必須にする | 一般知識: Kotlin の引き上げは全画面の実行コードに効くが、プロファイルのリグレッションテストは `しない` のため |
| 単体テストを追加しない | プロファイル「単体テスト」節（UI 層は書かない層。受け入れテストで確認する） |

## 7. 影響範囲・デグレ懸念

| 既存機能 | 懸念 | 確認 |
|---|---|---|
| インフォメーション画面 | 引数追加で生体認証（バージョン行）・プライバシーポリシー行の挙動が変わる | AC-6 |
| iOS のインフォメーション画面への遷移 | `InformationScreen` に `path` を渡す変更で、トップからの遷移・戻るが壊れる | AC-5・AC-6 を iOS で確認 |
| Android の Compose リソース | shared-ui の composeResources に `files/` を新設する。Android はワークアラウンド（`assembleAndroidMainComposeResources`）でリソースを assets にコピーしており、`files/` も含まれるかが未確認 | AC-3 を Android で確認 |
| 他アプリからの PDF 受け取り | `NavigationApp.kt` の受け取り時に `top` まで戻す処理（`popBackStack("top")`）。ライセンス画面の表示中に PDF を受け取っても `top` に戻る必要がある | 受け入れテストでライセンス画面の表示中に PDF を共有し、トップに戻ることを確認する（任意） |
| ビルド時間・アプリサイズ | ライブラリ追加（compose-m3 の UI・kotlinx-serialization 等）と JSON（ライセンス本文を含む）でサイズが増える | ビルド成功のみ確認 |
| README の「ナビゲーション」 | `Screen.kt` に画面が増える | doc-updater が `seabat-skills:update-readme` で更新する |
| Android アプリ全体（compileSdk 36→37） | 4モジュールすべてが Android 17（API 37）の SDK でコンパイルされる。targetSdk は 36 のままなので実行時の OS の挙動は変わらないが、(1) API 37 で非推奨になった API を既存コードが使っていると Kotlin の非推奨警告が増える、(2) `:androidApp:lintDebug` の検査結果が変わる（API 37 の SDK を前提にした検査、targetSdk が compileSdk より低いことの警告 `OldTargetApi` など）、(3) AGP 9.2.1 が API 37 を正式に扱えない場合は「新しい AGP を使うよう勧める」警告が出る | 下の「compileSdk の引き上げの確かめ方」 |
| Android アプリ全体（androidx.core 1.19.0） | 推移的に上がる androidx.core は、全画面（トップの PDF 一覧・ビューア・共有受け取り・インフォメーション）が間接的に使う互換ライブラリ。マイナー版の更新で既存の挙動が変わる可能性は低いが、ゼロではない | ビルド成功と AC-6 に加え、受け入れテストの際に Android でトップ画面から PDF を1つ開き、ビューアが表示されることを目視で確かめる（任意。プロファイルのリグレッションテストは `しない` のため。Kotlin の引き上げ後は AC-9 で必須の確認になる） |
| アプリ全体・両 OS（Kotlin 2.3.20→2.4.21、KSP 2.3.16、SKIE 0.10.16） | 全モジュールの実行コード（stdlib・Kotlin/Native ランタイム・Compose Compiler の生成コード・SKIE の Swift 向け API・navgraph の KSP 生成物）が変わる。PDF 一覧・ビューア・共有受け取り・インフォメーションのすべてに効く | 下の「Kotlin 2.4 への引き上げで影響しうること」「Kotlin 2.4 の引き上げの確かめ方」と AC-9 |

### compileSdk の引き上げの確かめ方

compileSdk だけを変えた状態（AboutLibraries を入れる前）と、AboutLibraries を入れた後の両方で行う。前者で出た警告・エラーは compileSdk 由来、後者で増えたものは AboutLibraries 由来と切り分けられる。

| 確かめること | 方法 | 合格の目安 |
|---|---|---|
| ビルドが通る | `./gradlew :androidApp:assembleDebug`（プロファイル「簡易検証」） | 成功。AGP の minCompileSdk 検査のエラーが出ない（compileSdk 37 だけの状態の確認は commit c3ab891 の時点で済み。以降は 4.0 節の順ごとに行う） |
| AGP が API 37 を扱える | 上のビルドログで `compileSdk` / `We recommend using a newer Android Gradle plugin` を含む警告を探す | 警告がない。出た場合はビルドが通っていても実装の報告に書く（`android.suppressUnsupportedCompileSdk` で消すかどうかは進行役に判断を返す。勝手に入れない） |
| 非推奨 API の警告 | `./gradlew :androidApp:assembleDebug --warning-mode all` の Kotlin コンパイルのログで `w:` の行を、compileSdk 36 のとき（develop）と比べる | 新しい警告がない。増えた場合は実装の報告に一覧で書く（直すのはエラーで止まるものだけ。警告の解消はスコープ外） |
| lint | `./gradlew ktlintCheck :androidApp:lintDebug`（プロファイル「lint」）。結果は `androidApp/build/reports/lint-results-debug.html` | エラーがない（本プロジェクトは lint の設定・baseline がなく、エラーでのみ失敗する）。警告の増加（`OldTargetApi` 等）は報告に書くだけで直さない |
| iOS に影響しない | `xcodebuild ... build`（プロファイル「ビルド」の iOS） | 成功（compileSdk は Android だけの設定。iOS は AboutLibraries の追加の影響だけを見る） |
| 実際の androidx.core の版 | `./gradlew :androidApp:dependencies --configuration debugRuntimeClasspath \| grep androidx.core:core` | 1.19.0 に解決される（想定どおり） |

### Kotlin 2.4 への引き上げで影響しうること

| 影響しうること | 中身 | 確かめ方（下の表） |
|---|---|---|
| 言語・コンパイラの警告 | Kotlin 2.4.0 で import の最後の部分への非推奨警告がなくなる、高階関数の戻り値の未使用の検査が強まるなど、`w:` の警告の数と中身が変わる。K1（`-language-version=1.9`）は使えなくなるが、本プロジェクトは指定していない | 警告の比較 |
| Compose Compiler | Compose Compiler が 2.4.21 になる。Kotlin 2.4.0 では安定性推論の不具合（stable だったクラスが Uncertain になり再コンポーズが増える）があったが 2.4.10 で修正済み。`StrongSkipping` などの機能フラグは本プロジェクトで指定していないため、2.4 で非推奨がエラーに上がった影響はない | ビルド・AC-9 の目視（画面のちらつき・入力の遅れがないか） |
| SKIE 経由の Swift API | SKIE が 0.10.16 になり、Swift から見える API（`SharedUI` フレームワーク）が変わりうる。Swift が使っているのは `AppModuleKt.doInitIosKoin()`、`TopHeaderViewControllerKt` / `TopContentViewControllerKt` / `InformationScaffoldViewControllerKt` / `ViewerScaffoldViewControllerKt` の各関数、`PdfAddBridge`・`SortSheetBridge`・`AppColors.shared` | iOS のビルド（Swift のコンパイルが通れば名前・引数は変わっていない） |
| KSP の生成物 | KSP 2.3.16 で skydoves navgraph の処理系（`@NavDestination` / `@NavEdge` / `@NavPreview`）を動かす。Kotlin 2.4 でモジュール名の既定が `{group}:{project_name}` に変わる（2.3.10 未満の KSP では生成に失敗しうる）。KSP 2.3.10 から KMP での `ksp(...)` 設定が非推奨になり、既定では設定の段階で例外になる（`gradle.properties` の `ksp.allow.all.target.configuration=true` で許可する） | Android・iOS のビルド（`kspAndroidMain` / `kspKotlinIosArm64` / `kspKotlinIosSimulatorArm64` が通るか）。`./gradlew :shared-ui:kspCommonMainKotlinMetadata` は、依存する `:shared-data:compileCommonMainKotlinMetadata` が引き上げ前（Kotlin 2.3.20）から expect class の検査で失敗するため確かめ方に使わない（実装中に確認）。非推奨警告は報告に書くだけ |
| iOS のビルド | Kotlin/Native 2.4.21 のツールチェーン（LLVM 21）を初回に取得する（数百 MB〜1 GB 程度。時間がかかる）。GC の既定が並行マーク（CMS）に変わる。最小対応 OS の既定が iOS 15 に上がる（アプリは 18.2 のため影響なし）。Xcode 27.2 は検証範囲（26.4）外 | iOS のビルドと AC-9 の目視 |
| Android の組み込み Kotlin | androidApp（`com.android.application` だけで Kotlin プラグインなし）は AGP の組み込み Kotlin でコンパイルされ、ルートで宣言した Kotlin プラグインの版（2.4.21）にそろう | `./gradlew :androidApp:buildEnvironment \| grep kotlin-gradle-plugin` |
| 単体テスト | `kotlin-test` が 2.4.21 になる。shared-domain・shared-data の commonTest（19 ファイル）が Android・iOS の両方で動く | `./gradlew allTests` |

### Kotlin 2.4 の引き上げの確かめ方

「順」は 4.0 節「実装の順序」。順 1（AboutLibraries なし）で出た警告・エラーは Kotlin 由来、順 2 以降で増えたものは AboutLibraries 由来と切り分けられる。

| 確かめること | 方法 | 合格の目安 | 行う順 |
|---|---|---|---|
| Android のビルド | `./gradlew :androidApp:assembleDebug` | 成功 | 1・2・4 |
| iOS のビルド（Kotlin） | `./gradlew :shared-ui:compileKotlinIosArm64 :shared-ui:compileKotlinIosSimulatorArm64` | 成功 | 1・2 |
| iOS のビルド（Swift を含む） | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' build`（プロファイル「ビルド」） | 成功。Swift のコンパイルエラーがない（SKIE 経由の API が変わっていない） | 1・2・4 |
| 単体テスト | `./gradlew allTests`（プロファイル「単体テスト」） | 全件成功。件数が引き上げ前（develop）と同じ | 1・4 |
| lint | `./gradlew ktlintCheck :androidApp:lintDebug`（プロファイル「lint」） | エラーがない | 1・4 |
| 使われている版 | `./gradlew :androidApp:buildEnvironment \| grep kotlin-gradle-plugin`、`./gradlew :androidApp:dependencies --configuration debugRuntimeClasspath \| grep kotlin-stdlib` | どちらも 2.4.21 | 1・2 |
| 警告の比較 | `./gradlew :androidApp:assembleDebug :shared-ui:compileKotlinIosSimulatorArm64 --rerun-tasks` のログの `w:` の行を、引き上げ前（develop）と比べる | 増えた警告は実装の報告に一覧で書く（直さない。エラーだけ直す） | 1 |
| 既存機能 | AC-9（受け入れテストで Android・iOS の両方） | PDF の一覧・表示・共有受け取りが今までどおり | 受け入れテスト |

### 止めて返す条件

次のどれかに当たったら、版を勝手に変えたり回避の設定を入れたりせず、実装を止めて呼び出し元へ返す（ユーザーの判断が要るスコープの変更になるため）。

- 4.0 節で「変えない」としたもの（Compose Multiplatform 1.11.1・AGP 9.2.1・Gradle 9.4.1・navgraph 0.2.0・ktlint Gradle プラグイン 14.2.0）が Kotlin 2.4.21 と組み合わせられず、版の更新が要ると分かった
- SKIE 0.10.16 で iOS のフレームワークが作れない、または Swift のコンパイルエラーが出て、直すのに Swift 側の書き換え（既存画面の呼び出しの変更）が要る
- KSP（navgraph の生成）が失敗し、KSP の版を変えても直らない
- 順 1 で `./gradlew allTests` に失敗するテストがあり、原因がテスト側ではなく既存コードの挙動の変化にある
- 既存コードの直しが、ビルドを通すための最小限（数か所）を超える
- Xcode 27.2 と Kotlin/Native 2.4.21 の組み合わせで iOS のビルドが通らない（Xcode の変更は開発環境の変更になるため）
- `kotlin.native.disableCompilerDaemon`・`-Xoverride-konan-properties`・`android.suppressUnsupportedCompileSdk` のような、警告や検査を抑える設定が要る
  - 例外: `gradle.properties` の `ksp.allow.all.target.configuration=true`（navgraph のための KSP の設定）は、ユーザーが承認済み（11 節「実装中の判断（3回目）」の答え A）のため止めずに入れる。これ以外の抑える設定が要るときは止めて返す

### リスク

- **compileSdk の引き上げ**: 11 節「実装中の判断」で compileSdk 37 に上げると決めた。上の「確かめ方」で問題が出た場合（ビルドが通らない、AGP 9.2.1 が API 37 を扱えない、lint のエラーが既存コードで出て直しが大きい）は、
  実装を止めて呼び出し元へ返す（AGP の引き上げや 14.1.0 への切り替えは、ユーザーの判断が要るスコープの変更になるため）
- **Kotlin の引き上げ**: 全モジュール・両 OS の実行コードが変わる。上の「止めて返す条件」に当たったら返す。退避（4.0 節の順 0）を戻し忘れると AboutLibraries の変更が失われるため、順 2 の最初に `git stash list` で `aboutlibraries-wip` があることを確かめる
- **一覧の古さ**: JSON を手で生成して commit するため、依存を追加・更新しても再生成を忘れると一覧が古くなる（未決-4。9 節の提案-1 で防ぐ）
- **ビルド時の通信**: AboutLibraries の Gradle プラグインは、既定（`offlineMode = false`）でライセンス本文（SPDX）をビルド時に取得することがある。これは開発者の PC での通信で、アプリの通信ではない（プライバシーポリシーとは矛盾しない）

## 8. 未決事項

> **決定（設計の承認・2026-12-28）**: 未決-1〜5 はすべて A（推奨）に決まった。提案-1（CLAUDE.md）・提案-2（iOS 操作レシピ）は反映する。
>
> Kotlin 2.4 への引き上げ（4.0 節）で新しい未決事項はない。連動するもの（Compose Multiplatform・KSP・SKIE・navgraph・ktlint・AGP・Gradle）はすべて、Kotlin 2.4.21 に対応した版があるか、今の版のまま組み合わせられることを一次情報で確認した。

### 未決-1 ライセンス一覧の作り方

| 選択肢 | 何が起きるか |
|---|---|
| A. AboutLibraries（推奨） | Gradle プラグインが依存から JSON を作り、KMP 対応の Compose UI で Android・iOS 同じ画面を出せる。ライブラリ追加（UI・kotlinx-serialization）でアプリが少し大きくなる。版の相性（7 節リスク）の確認が要る |
| B. Google の oss-licenses-plugin（`com.google.android.gms.oss-licenses-plugin` 0.13.0 + `play-services-oss-licenses` 17.5.3） | Android は Google が用意した画面（`OssLicensesMenuActivity`）を開くだけで済む。ただし Android 専用で、iOS は別の仕組み（C の手書き等）が要り、2つの一覧を保守することになる。Google Play services の SDK の一部であり、推移的に何が入るか（情報収集の有無を含む）は未確認で、プライバシーポリシーの「情報収集モジュールを搭載していない」との整合を調べる必要がある |
| C. 手書きの一覧（JSON か Kotlin の定数で、ライブラリ名・ライセンス本文を自分で書く） | 新しい依存が増えない。代わりに推移的依存（数十件）を手で洗い出して書く必要があり、依存の更新のたびに手で直す。漏れに気づきにくい |

- **推奨: A**。理由: Android・iOS で1つの仕組み・1つの画面にでき、推移的依存も自動で拾える。実行時は同梱の JSON を読むだけで通信しないため、プライバシーポリシーとも食い違わない

### 未決-2 一覧の見せ方

| 選択肢 | 何が起きるか |
|---|---|
| A. 新しい画面を追加し、インフォメーション画面から遷移する（方法C）（推奨） | 他の画面と同じ遷移（戻るボタン・端末の戻る）になる。画面追加ルール（方法C）に沿ったファイルが増える（Kotlin 4・Swift 1） |
| B. インフォメーション画面の上にボトムシート（またはダイアログ）で一覧を出す | 画面・ルートが増えず、ファイルは少ない。ただし一覧が長く、本文表示もシートの上に重なるため操作が窮屈になる。Android の戻る操作の扱いを自前で書く |

- **推奨: A**。理由: 一覧と本文の2段の表示があり、全画面のほうが読みやすい。既存ルール（方法C）があり実装の迷いがない

### 未決-3 Android と iOS で一覧に出すライブラリの範囲

| 選択肢 | 何が起きるか |
|---|---|
| A. 両 OS で同じ一覧（shared-ui の全依存 + androidApp だけの依存を手で追加）（推奨） | 実装が最も簡単。iOS でも Android 専用のライブラリ（AndroidX Activity・Biometric 等）が表示される。表示が多すぎることはライセンス上の問題にならない |
| B. OS ごとに実際に同梱するものだけに絞る（プラグインの `includeTargets = true` で各ライブラリの対象ターゲットを JSON に入れ、実行時に絞り込む） | 表示が正確になる。絞り込みのコードが増え、androidApp だけの依存を手で追加するときにターゲットの指定も要る |

- **推奨: A**。理由: 目的（同梱物のライセンスを示す）は A で満たせ、コードと保守が少ない

### 未決-4 一覧の元データ（JSON）を作るタイミング

| 選択肢 | 何が起きるか |
|---|---|
| A. 手で `exportLibraryDefinitions` を実行し、生成した JSON を commit する（推奨） | ビルドは今までどおり。JSON の差分がレビューで見える。依存を変えたときに再生成を忘れると一覧が古くなる（9 節の提案-1 で手順として明文化して防ぐ） |
| B. ビルドのたびに自動生成する（Compose リソースの準備タスクの前に export を実行するようタスクを繋ぐ） | 一覧が常に最新になる。shared-ui には既に Compose リソースのワークアラウンド（タスクの依存の手書き）があり、そこにさらにタスクの依存を足すことになる。ビルドのたびにプラグインがライセンス本文をネットから取りにいく場合があり、オフラインでのビルドに影響しうる |

- **推奨: A**。理由: AboutLibraries の KMP 向け README が案内する方法で、既存のビルドのワークアラウンドに手を入れずに済む

### 未決-5 ライセンス画面からの外部リンク

| 選択肢 | 何が起きるか |
|---|---|
| A. 外部リンク（ライブラリの Web サイト等）は出さず、アプリ内でライセンス本文を見せるだけにする（推奨） | 画面の操作はアプリ内で完結する。ライセンス本文は JSON に入っているので表示に困らない |
| B. 外部リンクを出し、タップで標準ブラウザを開く | プライバシーポリシー行と同じく、アプリ自身は通信しない（ブラウザが開く）のでポリシーとは食い違わない。ライブラリの詳細を見たい人には便利 |

- **推奨: A**。理由: 要件はライセンスの表示で、リンクは不要。外部へ出る導線を増やさない

## 9. ルール・スキル更新の提案

| # | 対象ファイル | 区分 | 変更案 | 根拠 |
|---|---|---|---|---|
| 1 | `CLAUDE.md`（「Rules」節の下） | 承認要 | 未決-4 が A の場合のみ。節「## ライセンス一覧の更新」を追加し、「`gradle/libs.versions.toml` や各モジュールの `build.gradle.kts` の依存を追加・更新したら、`./gradlew :shared-ui:exportLibraryDefinitions` を実行し、`shared-ui/src/commonMain/composeResources/files/aboutlibraries.json` の差分も同じ PR で commit する」と書く | JSON を手で生成する方式では、依存の更新時に再生成を忘れると一覧が古くなる。コードを読んでも分からない手順のため |
| 2 | `.claude/seabat-skills/operate-ios-app/recipe.md` | 直接更新可 | 「インフォメーション画面の本文（Compose）は…（行は上から「バージョン」「プライバシーポリシー」）」を「（行は上から「バージョン」「プライバシーポリシー」「オープンソースライセンス」）」に置き換え、「オープンソースライセンス」行の座標の例を追記する（座標は受け入れテストで測る） | 画面の行が増え、レシピの記述が実態と合わなくなるため |

## 10. 受け入れテスト

AC-8（Android と iOS で同じ結果）は、AT-1〜AT-7・AT-9 を両 OS で実行し、同じ結果になることで確かめる（専用のケースは置かない）。

| No. | AC | 確かめ方 | 対象 | 目的 | 手順 | 期待 | android | ios | ローカル |
|---|---|---|---|---|---|---|---|---|---|
| AT-1 | AC-1 | 端末 | 両方 | インフォメーション画面に3行が並ぶ | 1) アプリを起動 2) トップ右上の「インフォメーション」を開く 3) スクリーンショットで行を確認 | 上から「バージョン」「プライバシーポリシー」「オープンソースライセンス」の3行が並び、「オープンソースライセンス」の右端に「›」がある | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-2 | AC-2 | 端末 | 両方 | ライセンス一覧画面へ遷移する | 1) インフォメーション画面で「オープンソースライセンス」行をタップ（iOS は座標で押す） | 見出し「オープンソースライセンス」と左上の戻るボタンがある画面に遷移する | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-3 | AC-3 | 端末 | 両方 | 同梱ライブラリが名前・版・ライセンス名つきで出る | 1) AT-2 の画面で一覧を上下にスクロールして確認 2) Koin・Compose Multiplatform（Jetpack Compose / JetBrains Compose）・kotlinx.coroutines・AndroidX Lifecycle の各行を探す | 4つとも一覧にあり、各行に名前・版・ライセンス名（Apache-2.0 など）が出る。Android では composeResources の `files/` の JSON が読め、空の一覧やクラッシュにならない | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-4 | AC-4 | 端末 | 両方 | ライセンス本文が出て、閉じると一覧に戻る | 1) 一覧の「Koin」行（またはどれか1件）をタップ 2) 本文を確認 3) ダイアログの OK で閉じる | ライセンス本文のダイアログが出る。外部リンク（Website・Source のチップ）は出ない。OK で一覧に戻る | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-5 | AC-5 | 端末 | 両方 | 戻るボタン（Android は端末の戻る操作も）でインフォメーション画面に戻る | 1) AT-2 の画面で左上の戻るボタンをタップ 2) 再び「オープンソースライセンス」を開く 3) Android のみ端末の戻る操作（`adb shell input keyevent KEYCODE_BACK`）を行う | どちらの操作でもインフォメーション画面（3行）に戻る。iOS では戻ったあとさらにトップへ戻れる | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-6 | AC-6 | 端末 | 両方 | 「バージョン」行で生体認証が始まる | 1) インフォメーション画面で「バージョン」行をタップ 2) iOS: レシピの手順で Face ID を登録済みにし、タップ後に `pearl.match` を送る。ログ（`LocalAuthentication` の `viewDidAppear`）で認証画面の表示を確かめる。Android: 生体認証のプロンプトが出ることを確かめる（エミュレータに指紋が未登録なら登録するか、未登録時のメッセージが従来どおり出ることを確かめ、結果に書く） | 生体認証が始まる（Android はプロンプトまたは従来と同じ未登録時の表示、iOS は認証画面）。クラッシュしない | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-7 | AC-6 | 端末 | 両方 | 「プライバシーポリシー」行で標準ブラウザが開く | 1) インフォメーション画面で「プライバシーポリシー」行をタップ | 標準ブラウザが開く（アプリ内ではない）。戻るとアプリのインフォメーション画面に戻る | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-8 | AC-7 | コマンド | ローカル | マージ後の AndroidManifest に INTERNET 権限が増えていない | 1) `./gradlew :androidApp:processDebugMainManifest :androidApp:processReleaseMainManifest` 2) `androidApp/build/intermediates/merged_manifest/*/AndroidManifest.xml`（debug と release の両方）に `grep -c "android.permission.INTERNET"` | 件数が 0（release）。debug も 0（デバッグ用に別の権限が足されている場合は、develop との差分がないことを `git stash` を使わず develop の同じ出力と比べて確かめ、結果に書く） | 対象外 | 対象外 | PASS (2026-12-28) |
| AT-9 | AC-7 | 端末 | android | 機内モードでも一覧と本文が出る | 1) `adb shell cmd connectivity airplane-mode enable`（効かなければ設定アプリから）で機内モードにする 2) アプリを再起動し、インフォメーション → 「オープンソースライセンス」 3) 一覧を確認し、1件タップして本文を開く 4) 終了後に機内モードを解除する | 機内モードでも一覧と本文が表示される | PASS (2026-12-28, emulator-5554) | 対象外 | PASS (2026-12-28, iOS は差分の確認で代える) |
| AT-10 | AC-9 | 端末 | 両方 | 既存の PDF 一覧とビューアが動く | 1) 起動直後のトップ画面で追加済みの PDF 一覧を確認（なければ「PDF を追加」で `[test]` 接頭辞のファイル名の PDF を1つ追加）2) 一覧の PDF をタップ 3) ビューアを確認し、戻る | 一覧に PDF が表示される。タップでビューアが開き、PDF のページが描画される（空白・クラッシュなし）。戻るとトップに戻る | PASS (2026-12-28, emulator-5554) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-11 | AC-9 | 端末 | 両方 | 他アプリから PDF を共有するとトップの一覧に追加される | Android: 1) サンプル PDF を `[test]share.pdf` として `adb push` で `/sdcard/Download/` に置く 2) `adb shell am start -a android.intent.action.VIEW -t application/pdf -d <content URI>`（Files アプリ・ドキュメントUI から「開く」/共有で本アプリを選ぶ操作を Maestro で行ってもよい。`file://` が拒否される場合は content URI を使う）。iOS: 1) `xcrun simctl addmedia` は PDF に使えないため、Files アプリ（シミュレータ）に `[test]share.pdf` を置き（`xcrun simctl openurl "$UDID" file://<パス>` またはドラッグ代替として Safari で PDF を開く）、共有シートから本アプリを選ぶ 2) トップ画面の一覧を確認 | アプリがトップ画面（またはビューア）で受け取り、トップの一覧に `[test]share` の PDF が加わる。クラッシュしない | PASS (2026-12-28, emulator-5554 コールドブート後) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |
| AT-12 | 7節（任意） | 端末 | 両方 | ライセンス画面の表示中に PDF を受け取っても、トップに戻って受け取れる | 1) ライセンス一覧画面を表示したまま、AT-11 と同じ方法で PDF を共有する | `top` まで戻り、PDF が一覧に加わる（またはビューアが開く）。ライセンス画面が残らない | PASS (2026-12-28, emulator-5554 コールドブート後) | PASS (2026-12-28, iPhone 17 / iOS 27.2) | 対象外 |

- 後始末: AT-10・AT-11 で追加した `[test]` 接頭辞の PDF だけをアプリの操作（一覧の削除）で消す。`adb push` した `/sdcard/Download/[test]share.pdf` も消す。AT-9 の機内モードは必ず解除する
- AT-9 の iOS 版は置かない。iOS シミュレータは機内モードを切り替えられず、ホストの Wi-Fi を切るのは開発 Mac の操作を妨げるため。iOS の「通信しない」は、AT-8（Android）に加えて Info.plist 等にネットワーク用の設定が増えていないことを実装の差分で確かめる（要確認として報告済み）

## 11. 承認の材料

### 設計の承認（1版）

<!-- user-report:design -->
### 要点 インフォメーション画面に「オープンソースライセンス」の行と一覧画面を追加
- 内容: インフォメーション画面の「プライバシーポリシー」の下に「オープンソースライセンス ›」の行を加えます。タップすると新しい画面に移り、アプリが同梱しているライブラリを名前・版・ライセンス名つきで一覧にします。ライブラリをタップするとライセンス本文が出ます。一覧の元データは AboutLibraries というツールが依存ライブラリから自動で集めて JSON にし、Android と iOS が同じ画面（Compose Multiplatform）でそれを表示します。データはアプリに同梱するので、表示に通信は使いません。
- 理由: Apache-2.0 などのライセンスは、配布するアプリの中に著作権表示とライセンス文を載せることを求めるため、利用者がアプリ内で確認できるようにします。
### AC-1 インフォメーション画面に行が増える
- 条件: インフォメーション画面に上から「バージョン」「プライバシーポリシー」「オープンソースライセンス」の3行が並び、「オープンソースライセンス」の行の右端に「›」が出る
### AC-2 ライセンス一覧画面へ移る
- 条件: 「オープンソースライセンス」の行をタップすると、見出しが「オープンソースライセンス」で左上に戻るボタンのある画面に移る
### AC-3 同梱ライブラリが一覧に出る
- 条件: 一覧に、アプリが同梱しているライブラリ（少なくとも Koin、Compose Multiplatform、kotlinx.coroutines、AndroidX Lifecycle）が名前・版・ライセンス名とともに出る
### AC-4 ライセンス本文が読める
- 条件: 一覧のライブラリをタップするとライセンス本文が出て、閉じると一覧に戻る
### AC-5 インフォメーション画面に戻れる
- 条件: ライセンス一覧画面の戻るボタン（Android は端末の戻る操作も）でインフォメーション画面に戻る
### AC-6 既存の行の動きが変わらない
- 条件: 「バージョン」の行のタップで生体認証が始まり、「プライバシーポリシー」の行のタップで標準ブラウザが開く（今までどおり）
### AC-7 アプリが通信しない
- 条件: ライセンス一覧を開いてもアプリ自身は通信しない（Android のインターネット権限が増えない。機内モードでも一覧と本文が出る）。プライバシーポリシーの「インターネット通信を行わない」と食い違わないことを確かめる
### AC-8 Android と iOS で同じ結果
- 条件: 上の行の追加・遷移・一覧・本文・戻る・通信しないこと（AC-1〜AC-5、AC-7）が、Android と iOS の両方で同じ結果になる
### 未決-1 ライセンス一覧の作り方
- 決めること: ライブラリとライセンスの一覧を何で作るか
- 選択肢:
  - A. AboutLibraries: ビルド時に依存ライブラリ（間接的な依存も含む）からライセンス情報を自動で集め、Android・iOS で同じ画面を1つの仕組みで出せる。ライブラリが増える分、アプリが少し大きくなる。このプロジェクトの版に合うのは 15.1.1 で、そのままビルドできるか（Android の compileSdk を 36 から 37 に上げる必要がないか）を実装の最初に確かめる
  - B. Google の oss-licenses（Android 専用）: Android は Google が用意した画面を開くだけで済む。iOS には別の仕組みが要り、一覧を2つ保守することになる。Google Play services の一部なので、情報収集をするものが入らないか（プライバシーポリシーと食い違わないか）を別に調べる必要がある
  - C. 手書きの一覧: 新しい依存は増えない。間接的な依存まで含めて数十件を手で調べて書き、依存を更新するたびに手で直す。漏れに気づきにくい
- 推奨: A
- 理由: 両 OS を1つの仕組み・1つの画面で賄え、間接的な依存の漏れもない。アプリは同梱したデータを読むだけで通信しないので、プライバシーポリシーとも食い違わない
### 未決-2 一覧の見せ方
- 決めること: 一覧を新しい画面で出すか、インフォメーション画面の上に重ねて出すか
- 選択肢:
  - A. 新しい画面を追加して移る: 他の画面と同じく戻るボタン・端末の戻る操作で戻れる。プロジェクトの画面追加ルール（方法C）どおりにファイルが増える（Kotlin 4つ・Swift 1つ）
  - B. インフォメーション画面の上にボトムシートで出す: 画面は増えない。長い一覧と本文がシートに重なって窮屈になり、Android の戻る操作の扱いを自前で書く
- 推奨: A
- 理由: 一覧と本文の2段の表示があるので全画面のほうが読みやすく、既存のルールどおりに作れる
### 未決-3 Android と iOS で一覧に出す範囲
- 決めること: 両 OS で同じ一覧を出すか、OS ごとに実際に同梱するものだけにするか
- 選択肢:
  - A. 両 OS で同じ一覧: 作りが最も簡単。iOS にも Android 専用のライブラリ（AndroidX の生体認証など）が出る。多めに出してもライセンス上の問題はない
  - B. OS ごとに絞る: 表示は正確になる。絞り込みの処理と、手で補うライブラリの OS 指定が増える
- 推奨: A
- 理由: 「同梱物のライセンスを示す」という目的は A で満たせ、コードと手間が少ない
### 未決-4 一覧の元データを作るタイミング
- 決めること: ライブラリ一覧のデータ（JSON）を、手で作って保存するか、ビルドのたびに自動で作るか
- 選択肢:
  - A. 手で生成コマンドを実行し、できたファイルを commit する: ビルドの仕組みは今のまま。一覧の変化がレビューで見える。依存を更新したときに生成し忘れると一覧が古くなる（手順をプロジェクトの説明に書いて防ぐ。下の提案-1）
  - B. ビルドのたびに自動で作る: 一覧が常に最新になる。すでに回避策が入っている shared-ui のビルド設定にさらに手を加える。ビルド中にツールがライセンス文をネットから取りにいくことがあり、オフラインでのビルドに影響しうる
- 推奨: A
- 理由: ツールが KMP 向けに案内している方法で、既存のビルドの回避策に手を入れずに済む
### 未決-5 ライセンス画面からの外部リンク
- 決めること: ライブラリの Web サイトなどへのリンクを出すか
- 選択肢:
  - A. 出さない: アプリ内でライセンス本文を見せるだけにする。本文はアプリに入っているので困らない
  - B. 出して標準ブラウザで開く: プライバシーポリシーの行と同じくブラウザが開くだけで、アプリ自身は通信しない。ライブラリの詳細を見たい人には便利
- 推奨: A
- 理由: 必要なのはライセンスの表示で、リンクは要らない。アプリの外へ出る導線を増やさない
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-1 依存を変えたらライセンス一覧を作り直す手順を明記する
- 対象: `CLAUDE.md`（承認が必要）
- 変更内容: ライブラリを追加・更新したら、ライセンス一覧のデータを作り直すコマンドを実行し、できたファイルも同じ PR に含める、という手順を書き足す（一覧のデータを手で作る方式に決まった場合のみ）
- 理由: 手で作る方式では、依存を更新したときに作り直しを忘れると、アプリに出る一覧が古くなる。コードを読んでも気づけない手順なので、文書に残して防ぐ
### 提案-2 iOS 操作手順書のインフォメーション画面の行を更新する
- 対象: `.claude/seabat-skills/operate-ios-app/recipe.md`（直接更新してよい）
- 変更内容: インフォメーション画面の行の並びに「オープンソースライセンス」を加え、その行を押すときの座標の例を書き足す
- 理由: 画面の行が増え、テストで使う手順書の記述が実際の画面と合わなくなるため
<!-- /user-report -->

### 設計の承認の結果（1版）

| 項目 | 答え |
|---|---|
| 未決-1 ライセンス一覧の作り方 | A. AboutLibraries |
| 未決-2 一覧の見せ方 | A. 新しい画面 |
| 未決-3 一覧に出す範囲 | A. 両 OS で同じ |
| 未決-4 元データを作るタイミング | A. 手で生成して commit |
| 未決-5 外部リンク | A. 出さない |
| 提案-1・提案-2 | どちらも反映する（提案-2 は受け入れテストで座標が分かった後） |
| 設計 | 承認 |

### 実装中の判断（1周目の実装の最初の確認）

- 起きたこと: AboutLibraries 15.1.1 を入れると、`:androidApp:assembleDebug` が AGP の minCompileSdk 検査で失敗した。AboutLibraries 本体3つ（aboutlibraries-compose-m3-android / aboutlibraries-compose-core-android / aboutlibraries-core-android 15.1.1）と、推移的に 1.18.0→1.19.0 に上がる androidx.core / core-ktx が compileSdk 37 以上を求める
- 代替の 14.1.0 は compileSdk 36 でビルドできたが、`mergePlatformArtifacts` がなく、`LibrariesContainer` の API も v15 と異なる。Compose 1.10 向けの版
- 選択肢: A. compileSdk を 37 に上げて 15.1.1 を使う（推奨） / B. 14.1.0 に下げる
- 答え: **A**（2026-12-28）。compileSdk 36→37 と androidx.core 1.18.0→1.19.0 をスコープに入れる。targetSdk は 36 のまま。Android SDK の android-37.0 はこの Mac に導入済み

### 実装中の判断（2回目）

- 起きたこと: AboutLibraries 15.1.1 を入れると `:shared-ui:compileKotlinIosArm64` / `compileKotlinIosSimulatorArm64` が失敗した（`aboutlibraries-compose-m3-iosArm64Main.klib` の ABI 2.4.0、Kotlin 2.4.10 製。現在の Kotlin 2.3.20 は ABI 2.3.0 までしか読めない）。v15 は全版が Kotlin 2.4 製、14.x は Kotlin 2.3.20 製。Android のビルドは通る。15.1.1 は Android の kotlin-stdlib も 2.4.10 に引き上げる
- 選択肢: A. Kotlin を 2.4 に上げて 15.1.1 を使う / B. 14.x に下げる（進行役・実装担当の推奨）。B の場合の compileSdk 37 の commit（c3ab891）: 取り消す（推奨） / 残す
- 答え: **A（Kotlin を 2.4 に上げる）**、compileSdk 37 の commit は**残す**（2026-12-28）

### 設計の承認（2版: Kotlin 2.4 への引き上げ）

<!-- user-report:design -->
### 要点 Kotlin を 2.4.21 に上げ、連動する KSP と SKIE だけを合わせて上げる
- 内容: Kotlin を 2.3.20 から 2.4.21 に上げます。あわせて、Kotlin の版に合わせないと動かない2つを上げます。KSP（画面の関係を自動で集めるツール）は 2.3.2 から 2.3.16、SKIE（Kotlin を Swift から使いやすくするツール）は 0.10.12 から 0.10.16 です。Compose Multiplatform 1.11.1・AGP 9.2.1・Gradle 9.4.1・navgraph・ktlint は、今の版のまま Kotlin 2.4.21 と組み合わせられると公式の互換表とリリースノートで確かめたので、上げません。作業はまず Kotlin の引き上げだけを1つの commit にし、Android・iOS のビルドと既存の単体テストが通ることを確かめます。そのあとでライセンス一覧の導入、画面、インフォメーションの行と進めます。
- 理由: ライセンス一覧に使う AboutLibraries 15.1.1 は Kotlin 2.4 で作られており、今の Kotlin 2.3.20 では iOS のビルドが通らないためです。2.4 の中で 2.4.21 を選んだのは、今の AGP・Gradle の組み合わせが Kotlin の公式の検証範囲に入るのがこの版だからです。Kotlin の引き上げを別の commit にしておくと、不具合が出たときにどちらが原因か切り分けられます。
### AC-9 既存の機能が今までどおり動く
- 条件: Android と iOS の両方で、トップ画面に追加済みの PDF 一覧が出る、一覧の PDF をタップするとビューアにページが出る、他アプリから PDF を共有するとトップ画面の一覧に加わる（Kotlin の引き上げはアプリ全体の動くコードを変えるため、この確認を必須にします）
<!-- /user-report -->

- 答え: **AC-9 を含めて承認**（2026-12-28）

### 実装中の判断（3回目）

- 起きたこと: Kotlin 2.4.21・KSP 2.3.16・SKIE 0.10.16 にすると、`com.github.skydoves.navgraph` の適用時に「The 'ksp' configuration is deprecated in Kotlin Multiplatform projects」で失敗する。navgraph（0.2.0〜0.3.0）は共通の `ksp` 設定に処理系を足し、KSP は `ksp.allow.all.target.configuration` の既定が 2.3.9 まで true（警告）、2.3.10 以降 false（例外）
- 選択肢: A. KSP 2.3.16 のまま `gradle.properties` に `ksp.allow.all.target.configuration=true` を足す（推奨） / B. KSP を 2.3.9 に下げる / C. Kotlin を上げず AboutLibraries 14.x にする
- 答え: **A**（2026-12-28）

### レビュー（1周目）

<!-- user-report:review -->
### R-1 ライセンス一覧の一部のライブラリで、Android の実際の版と違う版が出る
- 区分: 推奨
- 起きること: Android でライセンス一覧を開くと、画面の移動に使うライブラリ（AndroidX Navigation）が「2.9.0」と出ます。アプリに実際に入っているのは 2.9.8 です。ライセンスの種類（Apache-2.0）と本文は同じです。
- 原因: 一覧の元データ（`shared-ui/src/commonMain/composeResources/files/aboutlibraries.json`）は、共有モジュール（shared-ui）の依存だけから作られます。Android アプリのモジュール（androidApp）が自分で新しい版を指定しているライブラリは、その版が反映されません。なお、まだ Android 側の依存の版を実際に出力して確かめてはいないので、確度は中程度です。
- 直すと: Android 側の依存の版を確かめ、違えば手書きの追加定義（`config/aboutlibraries/libraries/`）で正しい版を補います。一覧の版が実際と合います。代わりに、手で直す定義ファイルが増えます。版のずれは小さいので、既知の制約として今のままにすることもできます。

### R-2 手書きで補ったライブラリの版は、一覧を作り直しても更新されない
- 区分: 推奨
- 起きること: 将来、生体認証のライブラリ（biometric）や SKIE を上げたとき、手順どおりに一覧を作り直しても、この2つは古い版のまま一覧に出続けます。
- 原因: この2つは自動では集まらないため、`config/aboutlibraries/libraries/` に版を手で書いて補っています。作り直しのコマンドはこのファイルを書き換えません。CLAUDE.md に追加した「ライセンス一覧の更新」の手順にも、このファイルを直すことは書かれていません。
- 直すと: CLAUDE.md の手順に「これらのライブラリを上げたら、手書きの定義ファイルの版も直す」を一文足します。作り直しのたびに版のずれに気づけます。

### R-3 ライセンス本文のダイアログが、OS 標準のダイアログではない
- 区分: 推奨
- 起きること: 一覧のライブラリをタップして出るライセンス本文のダイアログは、Android・iOS 共通の Compose の部品です。アラート類のような OS 標準の見た目にはなりません。
- 原因: プロジェクトのダイアログのルール（`.claude/rules/dialog-addition.md`）は「ダイアログは各 OS 標準で出し、共有コードのダイアログは使わない」としています。一方、ライセンス本文のダイアログは、ライブラリ（AboutLibraries）が `OssLicensesContent.kt` の中で出します。ルールの検査対象は自分で書いたダイアログだけなので、違反とは判定されません。ただ、ルールの趣旨とは違います。確度は低い指摘です。
- 直すと: 実装は今のままで構いません。ルールに「ライブラリが中で出すダイアログは対象外」と書き足すと、今後のレビューで迷わなくなります（下の提案-2）。
<!-- /user-report -->

- 推奨の指摘の確認（1周目）: R-1 を**直す**（2026-12-28）。R-2・R-3 は文書の変更のため、結果の承認で提案-1・提案-2 として扱う

- R-1 の対応結果: 変更なし。androidApp の実際の依存解決でも navigation-compose は 2.9.0（`libs.androidx.navigation.compose` → `androidx-navigation = "2.9.0"`）。`navigationCompose = "2.9.8"` はどこからも使われていないカタログの項目で、指摘の前提が誤っていた。JSON 153件と androidApp の解決結果の版の不一致は0件

### 受け入れテストケースの作成

<!-- user-report:test -->
### AT-9 機内モードでの表示（iOS 版なし）
- 確かめたこと: ライセンス一覧と本文が、通信できない状態でも出るか。Android は機内モードにして確かめる。iOS 版のケースは作っていない。iOS シミュレータは機内モードに切り替えられず、ホストの Wi-Fi を切ると開発 Mac の操作を妨げるため。
- 期待: 機内モードでも一覧と本文が表示される（AC-7）。
- 起きたこと: ケースを作っただけで、まだ実行していない。
- 判定: 要確認（iOS の「通信しない」を、実装の差分（Info.plist などにネットワーク用の設定が増えていないこと）の確認で代えてよいか。それとも、ホストの Wi-Fi を切って確かめるか）
<!-- /user-report -->

- AT-9 の iOS の確かめ方: **差分の確認で代える**（2026-12-28）

### 受け入れテストの実行（1回目）

<!-- user-report:test -->
### AT-8 マージ後の AndroidManifest にインターネット権限が増えていないか
- 確かめたこと: Android のマニフェストを debug と release でマージし直し、インターネット権限（INTERNET）が入っていないかを調べました。
- 期待: どちらも 0 件（AC-7）。
- 起きたこと: debug も release も 0 件でした。権限は生体認証用の 2 つとアプリ内部用の 1 つだけです。
- 判定: 問題なし（PASS）
### AT-9 iOS 版 通信しないこと（実装の差分で確認）
- 確かめたこと: iOS 側の変更に、通信のための設定やコードが増えていないかを、develop との差分で調べました。シミュレータは機内モードにできないため、この方法で代えています。
- 期待: Info.plist などの設定、Swift のコード、Kotlin の iosMain のコードのどれにも、通信を許可する設定や通信 API が増えていない（AC-7）。
- 起きたこと: 設定ファイル類は一つも変更されていません。コードの変更は画面遷移と ViewController の包みだけで、通信に関する記述はありませんでした。
- 判定: 問題なし（PASS）
<!-- /user-report -->

<!-- user-report:test -->
### AT-3・AT-4・AT-5〜AT-7・AT-9〜AT-12 を確かめ切れていません
- 確かめたこと: ライセンス一覧の各ライブラリの表示、ライセンス本文のダイアログとそれを閉じる操作、戻る操作、生体認証、ブラウザ起動、機内モード、PDF 一覧・ビューア・共有受け取りの Android 版です。
- 期待: それぞれ受け入れテストケースの期待どおりに動くことです。
- 起きたこと: 一覧の表示と Koin のライセンス本文（チップなし）までは期待どおりでした。その後、Mac の負荷でエミュレータが応答しなくなり、System UI を再起動した結果、画面ロック（パターン入力）がかかって先へ進めなくなりました。
- 判定: 要確認（エミュレータのロック解除、または再起動をお願いします。解除後に残りのケースを再実行します）
<!-- /user-report -->

- Android の画面ロックへの対応: ユーザーがロックを解除し、Android の残りを再実行（2026-12-28）

### ルール・スキル更新の提案（受け入れテスト Android）

<!-- user-report:proposal -->
### 提案-1 操作レシピに長いスクロールの分割実行と ANR 時の対処を書き足す
- 対象: `.claude/seabat-skills/operate-android-app/recipe.md`（「操作の注意」節。更新運用で直接更新してよい区分）
- 変更内容: 次の2点を書き足す。(1) ライセンス一覧のようにスクロールが長い画面では、1回の Bash 呼び出しにスクロールと `layout` のループをまとめず、回数を区切って実行する。(2) Mac の負荷が高くエミュレータが ANR になったときは、「Close app」ではなく「Wait」を選ぶか、先に負荷を下げる。
- 理由: (1) ループが 120 秒のタイムアウトでバックグラウンドに回り、先に起動したものと後から起動したものが同じ端末を同時に操作して競合したため。(2) System UI の「Close app」を押すと端末が画面ロック（パターン入力）になり、受け入れテストを続けられなくなったため。
<!-- /user-report -->

<!-- user-report:proposal -->
### 提案-2 操作レシピに Android の PDF 共有テストの手順を書き足す
- 対象: `.claude/seabat-skills/operate-android-app/recipe.md`（「機能別確認レシピ」または「操作の注意」。更新運用で直接更新してよい区分）
- 変更内容: 「共有受け取り（AT-11 のような確認）では、`am start` の `file://` URI は本アプリに届いても取り込まれない。content URI に `--grant-read-uri-permission` を付けても shell では SecurityException になる。`adb push` したあと、`am start -a android.intent.action.VIEW_DOWNLOADS` で DocumentsUI の Downloads を開き、ファイルをタップして「Open with」から本アプリ（表示名は「シンプルPDFビューア」）を選ぶ方法を使う」と書き足す。あわせて、アプリのラベルは「シンプルPDFビューア」で、トップ画面のタイトル「PDF ビューア」とは別であることも書く。
- 理由: 設計書の AT-11 に書かれた `file://` / content URI の手順は、この端末では取り込まれないか SecurityException になった。DocumentsUI 経由の方法が確実にアプリの選択まで進めるため。
<!-- /user-report -->

### 受け入れテストの実行（Android 再開分）

<!-- user-report:test -->
### AT-11 他アプリから PDF を共有するとトップの一覧に追加される
- 確かめたこと: Downloads にある `[test]share.pdf` を DocumentsUI から本アプリで開いたとき、トップの一覧に PDF が加わるか。
- 期待: アプリが PDF を受け取り、トップの一覧に `[test]share` が加わる。クラッシュしない。
- 起きたこと: 「Open with」で本アプリを選んだ直後に、Android システムが応答しなくなった（ANR）。そのため、共有の取り込み結果を確認できなかった。
- 判定: 要確認（環境起因の疑い。Mac の負荷が下がってから、エミュレータの再起動またはコールドブートをして再実行したい。再実行してよいか確認したい）

### AT-12 ライセンス画面の表示中に PDF を受け取っても、トップに戻って受け取れる
- 確かめたこと: ライセンス一覧画面を表示したまま PDF を共有したとき、トップに戻って受け取れるか。
- 期待: トップまで戻り、PDF が一覧に加わる（またはビューアが開く）。ライセンス画面が残らない。
- 起きたこと: AT-11 の共有操作が済んでいないため、実行できなかった。
- 判定: 要確認（AT-11 と同じ。再実行するかの確認）
<!-- /user-report -->

- AT-11・AT-12（Android）の扱い: **再起動せずに再実行**（2026-12-28）

- AT-11・AT-12（Android）: 再起動せずの再実行は前回の ANR が残り進めず → ユーザーの選択でコールドブートして再実行し PASS（2026-12-28）。ANR・FATAL EXCEPTION のログなし

<!-- user-report:proposal -->
### 提案-3 操作レシピに Android の一覧の削除操作と「Open with」の2回目の見え方を書き足す
- 対象: `.claude/seabat-skills/operate-android-app/recipe.md`（「機能別確認レシピ」。更新運用で直接更新してよい区分）
- 変更内容: 次の2点を書き足す。(1) トップの PDF 一覧の削除は、行を右から左へ `adb shell input swipe 1000 <y> 100 <y> 500`（約500ms）でスワイプする（SwipeToDismissBox。長押しやタップではビューアが開くだけ）。(2) 共有の受け取りで「Open with」を2回目以降に出すと、本アプリが選択済みで「Open with シンプルPDFビューア」と「Just once」「Always」だけが出る。ボタンの座標は `android layout` の JSON から `Just once` の `center` を読んで押す（初回は本アプリの行の選択が先に必要）。
- 理由: 受け入れテストの後始末（`[test]` データの削除）と、共有受け取りの手順で、毎回探し直しになったため。
<!-- /user-report -->

### 結果の承認の結果

| 項目 | 答え |
|---|---|
| commit 列 | この commit 列で確定（2026-12-28） |
| 反映する提案 | R-2（CLAUDE.md）、R-3（dialog-addition.md）、Android 提案-1〜3（Android 操作レシピ）。設計の提案-2（iOS 操作レシピ）は承認済み |
