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

### スコープ外

- アプリ自身のライセンス表記（著作権表示）の追加
- バージョン行の生体認証・プライバシーポリシー行の挙動の変更
- 既存依存ライブラリの版の更新（Compose Multiplatform・Kotlin・compileSdk の引き上げを含む。必要と分かった場合は実装を止めて相談する。7 節「リスク」参照）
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

- [単体] の条件はない。今回追加するのは UI 層の Composable と画面遷移・ビルド設定だけで、プロファイルの「必ず書く層」（UseCase・Repository・ViewModel）を追加・変更しないため（プロファイル「単体テスト」節: UI は書かない層）

## 4. 変更方針

### 4.1 ライセンス一覧の作り方（未決-1 の推奨案）

[AboutLibraries](https://github.com/mikepenz/AboutLibraries)（mikepenz）を使う。Gradle プラグインがビルド時に依存ライブラリの POM からライブラリ名・版・ライセンスを集めて JSON に書き出し、
UI ライブラリ（`aboutlibraries-compose-m3`）がその JSON を読んで一覧とライセンス本文を表示する。iOS を含む KMP に対応している（README の対応プラットフォーム: Android, JVM desktop, iOS, native, JS, Wasm）。

**版の選び方**（README「Latest releases」の対応表より。2026-12 時点で確認）

| AboutLibraries | 対応 Compose | 備考 |
|---|---|---|
| 15.4.0-rc01 | 1.13.x | Kotlin 2.5。プレリリース |
| 15.3.0（最新安定版） | 1.12.x | Kotlin 2.4 / compileSdk 37 |
| **15.1.1** | **1.11.x** | Kotlin 2.4 / compileSdk 37。本プロジェクトの Compose Multiplatform 1.11.1 に合う最新版 |
| 14.1.0 | 1.10.x | 予備（15.1.1 が使えない場合） |

- 本プロジェクトは Compose Multiplatform 1.11.1・Kotlin 2.3.20・compileSdk 36 のため、**15.1.1** を使う
- 対応表の「Kotlin 2.4 / Compile 37」はライブラリ自身のビルド環境。ライブラリの公開設定（`gradle.properties` の `com.mikepenz.kotlin.version=2.2`）から、Kotlin 2.3.20 で利用できる見込みだが、
  Android の compileSdk 37 を要求される（AAR の `minCompileSdk`）可能性は未確認。実装の最初に `./gradlew :androidApp:assembleDebug` と iOS ビルドで確かめ、
  compileSdk の引き上げが必要なら実装を止めて呼び出し元に返す（スコープ外の版更新になるため）。代替は 14.1.0（7 節「リスク」）
- API は v15 で変わっている（`LibrariesContainer` の引数が `badges` / `detailMode` などに変更。MIGRATION.md）。実装時は 15.1.1 の README・MIGRATION.md を context7（`/mikepenz/aboutlibraries`）で確認する

### 4.2 ビルド設定（shared-ui）

- `gradle/libs.versions.toml` に `aboutLibraries = "15.1.1"`、ライブラリ `aboutlibraries-core` / `aboutlibraries-compose-m3`、プラグイン `com.mikepenz.aboutlibraries.plugin` を追加する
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

- `LibrariesContainer` の表示: 名前・版・ライセンス名を出し（`badges` の author / version / license）、`funding`・`description` は出さない。ライセンス本文はライブラリのタップで表示する（`detailMode` は 15.1.1 の既定。ダイアログかシートかは 15.1.1 の API を見て、既定の表示を使う）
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
- `config/aboutlibraries/libraries/*.json`（androidApp 固有の依存などを補う場合のみ）

### 変更

- `gradle/libs.versions.toml`（版・ライブラリ・プラグイン）
- `build.gradle.kts`（ルート。プラグインの `apply false`）
- `shared-ui/build.gradle.kts`（プラグイン適用・依存追加・`aboutLibraries { }` 設定）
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

### リスク

- **版の相性**: AboutLibraries 15.1.1 は compileSdk 37 でビルドされている。AAR が compileSdk 37 を要求した場合、本プロジェクト（36）ではビルドできない。
  その場合は実装を止めて呼び出し元へ返し、「compileSdk を 37 に上げる」か「14.1.0（Compose 1.10 系）に下げる」かをユーザーに決めてもらう
- **一覧の古さ**: JSON を手で生成して commit するため、依存を追加・更新しても再生成を忘れると一覧が古くなる（未決-4。9 節の提案-1 で防ぐ）
- **ビルド時の通信**: AboutLibraries の Gradle プラグインは、既定（`offlineMode = false`）でライセンス本文（SPDX）をビルド時に取得することがある。これは開発者の PC での通信で、アプリの通信ではない（プライバシーポリシーとは矛盾しない）

## 8. 未決事項

> **決定（設計の承認・2026-12-28）**: 未決-1〜5 はすべて A（推奨）に決まった。提案-1（CLAUDE.md）・提案-2（iOS 操作レシピ）は反映する。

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

| ID | プラットフォーム | 結果 | 備考 |
|---|---|---|---|
| （未実施） |  |  |  |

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
