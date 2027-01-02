# hybrid-cmp-pdf-viewer

KMP + CMP のハイブリッド構成の PDF ビューアアプリ。
iOS は SwiftUI ナビゲーション + ComposeUIViewController、Android は Jetpack Navigation + Compose。

## Tech Stack

- Kotlin Multiplatform / Compose Multiplatform 1.10.3
- Android: Jetpack Navigation Compose
- iOS: SwiftUI NavigationStack + ComposeUIViewController
- DI: Koin

## Project Structure

Gradle マルチモジュール構成。KMP 公式推奨では単一 `shared` モジュールだが、本プロジェクトは
クリーンアーキテクチャ（UI / Domain / Data）に沿って `shared` を 3 モジュールに分割している。
iOS アプリ（`iosApp`）は Xcode 管理で Gradle の対象外。

| モジュール | 役割 / 層 | ターゲット |
|---|---|---|
| `androidApp` | Android アプリ（Jetpack Navigation Compose） | Android |
| `shared-ui` | UI 層（Compose Multiplatform） | Android + iOS |
| `shared-domain` | ドメイン層（UseCase / Entity / Repository IF） | Android + iOS |
| `shared-data` | データ層（Repository 実装 / DataSource） | Android + iOS |
| `iosApp` | iOS アプリ（SwiftUI・Xcode 管理、Gradle 非対象） | iOS |

各 shared モジュールは AGP の `androidLibrary { }` プラグイン + `iosArm64()` / `iosSimulatorArm64()` を
ターゲットに持ち、`commonMain` / `androidMain` / `iosMain`（+ `commonTest`）のソースセットで構成される。
全 Kotlin パッケージのルートは `dev.seabat.cmp.pdfviewer`（ツリー内では `.../` で省略）。

```
hybrid-cmp-pdf-viewer/
├── androidApp/                     # Android アプリ (namespace: ...pdfviewer)
│   └── src/main/kotlin/.../pdfviewer/
│       └── screen/{top,information}/
├── shared-ui/                      # UI 層 (namespace: ...sharedui)
│   └── src/
│       ├── commonMain/kotlin/.../pdfviewer/
│       │   ├── screen/{top,information,viewer}/
│       │   ├── navigation/  theme/  di/
│       │   └── Platform.kt
│       ├── androidMain/.../screen/viewer/, resource/
│       └── iosMain/.../viewcontroller/{top,information,viewer}/, screen/viewer/
├── shared-domain/                  # ドメイン層 (namespace: ...shareddomain)
│   └── src/{commonMain,commonTest,androidMain,iosMain}/kotlin/.../shareddomain/
│       └── usecase/  repository/  entity/  util/  di/
├── shared-data/                    # データ層 (namespace: ...shareddata)
│   └── src/{commonMain,commonTest,androidMain,iosMain}/kotlin/.../shareddata/
│       └── datasource/  repository/  di/    # datasource は android/ios に actual 実装
└── iosApp/                         # iOS アプリ (SwiftUI, Xcode 管理)
    └── iosApp/
        ├── iOSApp.swift, NavigationView.swift
        └── Screen/{Top,Information,Viewer}/
```

参考: [Compose Multiplatform / KMP 推奨プロジェクト構成](https://kotlinlang.org/docs/multiplatform/multiplatform-project-recommended-structure.html)

## Rules

実装ルールは `.claude/rules/` 配下に置いている。各ルールは frontmatter の `paths:` で対象ファイルを限定しており、
該当ファイルを読み書きしたときだけ読み込まれる（コンテキスト節約のため）。ファイルに触れる前の設計・調査の段階でも
ルールが必要になるため、以下の作業を行う場合は、**着手前に必ず対応するルールを Read する**。

各ルール末尾の「## 判定基準」節は、seabat-skills の `check-project-rule-compliance` がレビューで差分を判定するのに使う。

| 作業内容 | ルール |
|---|---|
| 画面の追加・変更（方法A/B/C、ナビゲーション更新、NavGraph アノテーション） | `.claude/rules/screen-addition.md` |
| ユースケース / リポジトリ / データソースの追加（Koin 登録を含む） | `.claude/rules/usecase-addition.md` |
| ダイアログ・アラートの追加 | `.claude/rules/dialog-addition.md` |
| Android Library モジュールでの BuildConfig 利用 | `.claude/rules/android-buildconfig.md` |

## ライセンス一覧の更新

`gradle/libs.versions.toml` や各モジュールの `build.gradle.kts` の依存を追加・更新したら、
`./gradlew :shared-ui:exportLibraryDefinitions` を実行し、
`shared-ui/src/commonMain/composeResources/files/aboutlibraries.json` の差分も同じ PR で commit する。
JSON はビルドで自動生成されないため、再生成を忘れるとライセンス一覧が古くなる。

手書きで補っている定義ファイル `config/aboutlibraries/libraries/`（`androidx_biometric.json`、`co_touchlab_skie_runtime_kotlin.json`、
`co_touchlab_skie_runtime_swift.json`）は `exportLibraryDefinitions` では更新されない。
biometric や SKIE の版を上げたら、これらのファイルの版も手で直す。

## リリースの自動化

`.github/workflows/`・`fastlane/`・`Gemfile`・`.xcode-version`、アプリのバージョンの置き場所
（`androidApp/build.gradle.kts`・`iosApp/Configuration/Config.xcconfig`）、Bundle ID・applicationId を変えるときは、
着手前に `docs/release-automation.md` を読む。lane がこれらのファイルの書式を読み取っているため、
書式を変えるとリリースの時に初めて失敗する。
