# ネイティブ、CMP ハイブリッド PDF Viewer

### 概要

「シンプルPDFビューア」は、端末から選んだ PDF や、他のアプリから共有された PDF を一覧にまとめて読める、Android / iOS 向けのアプリ。

画面の UI は Compose Multiplatform で共通化し、画面遷移と PDF の描画は各 OS のネイティブの仕組みを使っている（画面遷移は、Android が Jetpack Navigation Compose、iOS が SwiftUI の NavigationStack）。どこまで共通化するかは、画面ごとに 3 つの方法を使い分けている（「[UI 構成](#ui-構成)」を参照）。

このプロジェクトは、既存の Android / iOS ネイティブアプリに、ネイティブ UI を残したまま Compose Multiplatform を適用する方法のヒントになる。

### スクリーンショット

iOS の画面。

<div align="center">
  <img src="docs/store-listing/ios/iphone_1_list.png" height="380" alt="iOS の PDF 一覧画面">
  <img src="docs/store-listing/ios/iphone_2_viewer.png" height="380" alt="iOS の PDF 閲覧画面">
  <img src="docs/store-listing/ios/iphone_3_sort.png" height="380" alt="iOS の並び替え画面">
</div>

### ダウンロード

このアプリは以下のストアからダウンロードできる。

<div align="center">
  <a href="https://play.google.com/store/apps/details?id=dev.seabat.cmp.pdfviewer"><img src="https://play.google.com/intl/en_us/badges/static/images/badges/ja_badge_web_generic.png" alt="Google Play で手に入れよう" height="52" align="middle"></a>
  <a href="https://apps.apple.com/jp/app/id6853034862"><img src="https://tools.applemediaservices.com/api/badges/download-on-the-app-store/black/ja-jp?size=250x83&releaseDate=1276560000" alt="App Store からダウンロード" height="40" align="middle"></a>
</div>

### モジュール構成

Compose Multiplatform フレームワークの構成。

<div align="center">
  <img src="docs/CMP_In_Native_Architecture.png" width="600" alt="CMP_In_Native_Architecture.png">
</div>

### UI 構成

本プロジェクトにおける Compose Multiplatform による UI の共通化は画面または画面のコンテンツ部分に限定する。以下の３つの共通化方法を用いる。 

| 方法 |                    | Android   | iOS         |共通化範囲 |例      |
|------|--------------------|-----------|-------------|---------|--------|
| A    |Scaffold の部品であるヘッダーとコンテンツを CMP で共通化する。|ネイティブ側に Screen コンポーザブル関数と Scaffold を配置して CMP の ヘッダーとコンテンツ を呼び出す。   |ネイティブ側に View protocol を実装した Screen  struct と VStack 等を配置して CMP の ヘッダーとコンテンツ を呼び出す。   |小 |TopScreen | 
| B    |Scaffold のラッパーを CMP で共通化する。|ネイティブ側に Screen コンポーザブル関数を配置し、CMP の Scaffold ラッパーを呼び出す。   |ネイティブ側に View protocol を実装した Screen  struct を配置して Scaffold ラッパーを呼び出す。  |中 |InformationScreen |
| C    |Scaffold のラッパーを CMP で共通化し、ラッパーを画面とする。|ネイティブ側に画面コンポーザブル関数を配置せず、CMP の Scaffold ラッパーを画面として使用する。  |ネイティブ側に View protocol を実装した Screen  struct を配置せず、CMP の Scaffold ラッパーを画面として使用する。   |大 |ViewerScreen(ViewerScaffoldComposeView) |


<div align="center">
  <img src="docs/CMP_In_Native化案-UI共通化.png" width="600" alt="CMP_In_Native化案-UI共通化.png">
</div>

### ナビゲーション

Android のナビゲーションには Jetpack Navigation Compose を使用し、[skydoves/compose-navy-graph](https://github.com/skydoves/compose-navy-graph) プラグインを適用している。

各画面に以下のアノテーションを付与することで、IDE の **NavGraph Graph** パネルに画面遷移グラフとプレビューを表示できる。

| アノテーション | 用途 |
|---|---|
| `@NavGraphRoot` | ナビゲーションのルート画面（`TopScreen`）に付与 |
| `@NavDestination(route = Screen.Xxx::class)` | ナビゲーションの遷移先画面に付与 |
| `@NavEdge(to = Screen.Xxx::class)` | 画面間の遷移エッジを定義 |
| `@NavPreview(route = Screen.Xxx::class, primary = true)` | 各画面のプレビュー関数に付与し、NavGraph Previews にサムネイルを表示 |

ルート定義は `shared-ui/src/commonMain/.../navigation/Screen.kt` に配置している。

### AI 支援開発

本プロジェクトは、[Claude Code](https://claude.ai/code) のプラグイン **[seabat-skills](https://github.com/seabat/seabat-skills)** を使って開発している。
機能の開発を seabat-skills のエージェントとスキルに任せられる（レビュー時のルール検査も seabat-skills のスキルが行う）。

| ユースケース | 何をするか | コマンドの例 |
|---|---|---|
| 機能の開発（新規・改善） | 要件を渡すと、設計・実装・レビュー・テストをエージェントが進める。人は設計と結果を承認する | `/seabat-skills:feature-workflow PDF 一覧を名前順に並べ替える`（小さな修正は `--quick`） |

プロジェクト固有の設定（コマンド・ブランチ・端末など）は [`.claude/seabat-skills/profile.md`](.claude/seabat-skills/profile.md)、
実装ルールは [`.claude/rules/`](.claude/rules/) にある。

### ブランチ戦略

[Git Flow](https://nvie.com/posts/a-successful-git-branching-model/) に従う。
開発ブランチは `develop`、feature ブランチは `feature/xxx` として `develop` から作り、`develop` へ PR を出す。

### セットアップ

#### 必要な環境

- JDK 17 以上（ターミナルで `./gradlew` を実行する場合）
  - ビルドに使う JDK 21 は Gradle が自動で取得する（`gradle/gradle-daemon-jvm.properties`）
  - Android Studio からのビルドだけなら用意は不要
- Android Studio または IntelliJ IDEA
- Xcode（iOS ビルドの場合）

#### seabat-skills プラグインの導入

AI 支援開発に [seabat-skills](https://github.com/seabat/seabat-skills) を使う。
開発するマシンごとに、seabat-skills の README の「[インストール](https://github.com/seabat/seabat-skills#インストール)」に従って導入する。

#### ビルドと実行

- Android: IDE ツールバーの実行ウィジェットから実行構成を使用するか、ターミナルから直接ビルドする。
  - macOS / Linux
    ```shell
    ./gradlew :androidApp:assembleDebug
    ```
  - Windows
    ```shell
    .\gradlew.bat :androidApp:assembleDebug
    ```
- iOS: IDE ツールバーの実行ウィジェットから実行構成を使用するか、[/iosApp](./iosApp) ディレクトリを Xcode で開いて実行する。

#### テスト

テストは `shared-domain` / `shared-data` / `shared-ui` の `commonTest` と、`shared-data` の `iosTest`（iOS の保存処理）にある。

```shell
./gradlew allTests
```

#### コードスタイル (ktlint)

- チェック:
  ```shell
  ./gradlew ktlintCheck
  ```
- フォーマット:
  ```shell
  ./gradlew ktlintFormat
  ```

無効にしているルールと対象外のファイルは [`.editorconfig`](.editorconfig) にある。

---

### 既知の問題とワークアラウンド

#### CMP リソースが Android APK に含まれない問題

**影響バージョン**: AGP 9.2.1 + CMP 1.11.1

**症状**: `stringResource()` を使う Composable に遷移すると以下の例外でクラッシュする。

```
MissingResourceException: Missing resource with path:
  composeResources/{package}.generated.resources/values/strings.commonMain.cvr
```

**原因**: `shared-ui` モジュールが使用する `com.android.kotlin.multiplatform.library` プラグインは AGP 9.x で導入された KMP 専用の Android ライブラリプラグインである。CMP の `CopyResourcesToAndroidAssetsTask` は従来の `com.android.library` プラグインの assets ディレクトリ API を前提としており、新しいプラグインに対応していないため `outputDirectory` が設定されず、`composeResources/` 以下の CVR ファイルが AAR・APK に含まれない。

**ワークアラウンド**: 以下の2ファイルで回避している。

| ファイル | 内容 |
|---|---|
| `shared-ui/build.gradle.kts` | `assembleAndroidMainComposeResources` タスクを追加し、`commonMain` の prepared resources を package prefix 付きで assembled ディレクトリへコピーする |
| `androidApp/build.gradle.kts` | `android.sourceSets["main"].assets.srcDirs` で生成ディレクトリを追加し、`mergeDebugAssets` / `mergeReleaseAssets` が `assembleAndroidMainComposeResources` の後に実行されるよう依存を宣言する |

**解除条件**: 以下のコマンドが `BUILD SUCCESSFUL` で完了したら、両ファイルの `[ワークアラウンド]` コメントが付いたブロックを削除できる。

```shell
./gradlew :shared-ui:copyAndroidMainComposeResourcesToAndroidAssets
```

CMP または AGP のいずれかが対応することで解決する見込み。

