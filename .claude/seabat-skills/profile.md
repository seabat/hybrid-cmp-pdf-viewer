# seabat-skills プロジェクトプロファイル（hybrid-cmp-pdf-viewer）

seabat-skills プラグインのスキル・エージェント（`seabat-skills:feature-workflow` 一式や、単独で使う verify-regression・
operate-android-app 等）が読む、**このプロジェクト固有の値**をまとめたファイル。

- 見出し（`## …`）と表の列名・項目名は各スキルが参照するため変更しないこと
- 項目が存在しない・空欄の場合、その工程は「未実施（プロファイル未定義）」として報告し、フローは止めない

---

## 基本

| 項目 | 値 |
|---|---|
| 言語 | 日本語（コード内コメント・commit メッセージ・PR・ドキュメント） |
| ルール索引 | `CLAUDE.md` の「Rules」節 |
| ルールディレクトリ | `.claude/rules/` |

- ルールディレクトリの各ルールファイルの末尾に「## 判定基準」節（チェック対象ファイルと、
  ID 付きのチェック項目・必須 / 推奨）を置くと、`seabat-skills:check-project-rule-compliance` がそれに従って差分を判定する

## ブランチ

| 項目 | 値 |
|---|---|
| 開発ブランチ | `develop` |
| feature ブランチのプレフィックス | `feature/` |

- ブランチの作成は「役割とスキル」節の「ブランチ作成」行のスキルが行う（行がなければ `seabat-skills:create-feature-branch`）
- `seabat-skills:create-feature-branch` は Git Flow 向けで、`develop` がないと止まる。本ファイルを読まず、
  `git config gitflow.branch.develop` / `gitflow.prefix.feature`、なければ既定値 `develop` / `feature/` を使う。
  上の表の値はスキル側の値と一致させること
- Git Flow 以外（GitHub Flow など）のプロジェクトは、`seabat-skills:feature-workflow` の「ブランチ作成スキルとの約束事」を
  満たす自前のスキルを「ブランチ作成」行に書く

## 設計書

| 項目 | 値 |
|---|---|
| 置き場所 | `docs/design/` |
| ファイル名 | `<機能名>.md`（機能名はブランチ作成スキルの `estimate` の結果） |

## コマンド

| 用途 | コマンド | 実行条件 |
|---|---|---|
| 整形 | `./gradlew ktlintFormat` | 常に |
| 簡易検証 | `./gradlew :androidApp:assembleDebug` | 常に |
| lint | `./gradlew ktlintCheck :androidApp:lintDebug` | 常に |
| 単体テスト | `./gradlew allTests` | 常に |
| ビルド | `./gradlew :androidApp:assembleDebug` | 常に（Android） |
| ビルド | `xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug -destination 'generic/platform=iOS Simulator' build` | 常に（iOS） |
| 追加検証 | `actionlint` | `.github/workflows/` を変えたとき |

## アプリのコード

| 項目 | 値 |
|---|---|
| パス | `androidApp/`、`shared-data/`、`shared-domain/`、`shared-ui/`、`iosApp/`、`build.gradle.kts`、`settings.gradle.kts`、`libs.versions.toml`、`gradle.properties` |

- 差分がどれにも当たらなければ、`seabat-skills:feature-workflow` は単体テストとリグレッションテストを省く
  （ドキュメント・スキルだけの変更などで、アプリ向けのテストを回さないため）
- 空欄・この節がない場合は省かない（他の項目と違い「未実施」にはせず、通常どおり行う）

## 単体テスト

| 項目 | 値 |
|---|---|
| テストの置き場所 | `shared-data/src/commonTest/`、`shared-domain/src/commonTest/`、`shared-ui/src/commonTest/`、`shared-data/src/iosTest/` |
| 必ず書く層 | UseCase、Repository、ViewModel |
| 書かない層 | UI、プラットフォーム固有の実装（受け入れテストで確認する）。ただし、保存形式の変更や移行など、データを失いうる処理は書く |

## プラットフォーム

| プラットフォーム | 標準端末 | 物理端末 | 操作スキル | 操作レシピ |
|---|---|---|---|---|
| android | `Pixel_9` | `--device android` 指定時のみ使用可 | `seabat-skills:operate-android-app` | `.claude/seabat-skills/operate-android-app/recipe.md` |
| ios | `iPhone 18 Pro` | `--device ios` 指定時のみ使用可 | `seabat-skills:operate-ios-app` | `.claude/seabat-skills/operate-ios-app/recipe.md` |

- 端末の起動・ビルド・インストール・アプリ起動は、各操作スキル（seabat-skills の操作スキルでは操作レシピ）の「起動手順」に従う
- テストで登録するデータの接頭辞: `[test]`（終了時にこの接頭辞のデータのみ削除する。既存データには触れない）
- 失敗時スクリーンショットの保存先: `.claude/seabat-skills/screenshots/`

### 環境起因とみなす事象（差し戻さない）

- 端末・シミュレータに接続できない
- ビルド環境（SDK・Xcode）の不足

## リグレッション

「リグレッションテスト」の行は `seabat-skills:feature-workflow` が読み、工程 7（リグレッションテスト）を行うかを決める。
行・節がない、または値が空なら `しない`。`する` にするときは「役割とスキル」節に「リグレッション」行も書く（`しない` なら「リグレッション」行があっても使わない）。

ほかの行は `seabat-skills:verify-regression` が読む（Android と iOS の両方を持つアプリ向け。「プラットフォーム」節に `android` と `ios` の行が必要。
自前のリグレッションスキルを使う場合や、`しない` の場合は不要）。

| 項目 | 値 |
|---|---|
| リグレッションテスト | `しない` |
| テストケース集 |  |
| 画面と機能の情報源 |  |
| 再発防止チェック |  |

### 影響範囲の求め方

| 変更ファイル | 影響範囲の求め方 |
|---|---|

- 表がなければ、スキル既定の KMP 向けの求め方（画面・ViewModel・UseCase・Repository・DataSource・DB・ナビゲーション/DI・ビルド設定）で選ぶ

## commit

| 項目 | 値 |
|---|---|
| /feature-workflow の中の commit に付ける環境変数 |  |

- commit は `seabat-skills:commit-changes` で作る。このスキルは本ファイルを読まないため、
  /feature-workflow とエージェントは上の環境変数を `--env <変数>=<値>` として渡す
- メッセージの形式は本ファイルには書かない。プロジェクトの commit ルール（CLAUDE.md・CONTRIBUTING.md・`.claude/rules/` 等。
  なければリポジトリの前例）から `seabat-skills:commit-changes` が決める

## レビュー

| 項目 | 値 |
|---|---|
| `/code-review` のレベル | `medium` |

## README

`seabat-skills:update-readme` が読む。README ごとに、管轄するセクションと情報源を書く。表にないセクションは更新しない。

| README | 管轄するセクション | 情報源 |
|---|---|---|
| `README.md` | 「ナビゲーション」「AI 支援開発」「ブランチ戦略」「セットアップ」 | `.claude/rules/screen-addition.md` の「アノテーション一覧」・`shared-ui/src/commonMain/kotlin/dev/seabat/cmp/pdfviewer/navigation/Screen.kt`（ナビゲーション）、`.claude/seabat-skills/profile.md`・seabat-skills のスキル（AI 支援開発のコマンドの例）、`profile.md` の「ブランチ」節（ブランチ戦略）、`gradle/gradle-daemon-jvm.properties`（JDK の版）・`profile.md` の「コマンド」節（ビルド・テスト・整形・lint）・`.editorconfig`（セットアップ） |

- 管轄外（手動管理。変更しない）: 「概要」「スクリーンショット」「ダウンロード」「モジュール構成」「UI 構成」「既知の問題とワークアラウンド」
- 見出しのレベルは既存の書き方（`#` の下に `###`、その下に `####`）を踏襲する
- 「AI 支援開発」はユースケースごとに「何をするか（1文）・コマンドの例」だけを表で書き、スキル・エージェントの説明は書かない

## README 更新のきっかけ

| 項目 | 値 |
|---|---|
| パス | `.claude/seabat-skills/profile.md`、`.claude/rules/screen-addition.md`、`Screen.kt`、`gradle/gradle-daemon-jvm.properties`、`.editorconfig` |

- `seabat-skills:feature-workflow` は、反映する提案がなく、差分がどれにも当たらなければ、工程 9 で README を更新しない
  （README に関係しない開発で、README と情報源を読み比べるだけの実行を省くため）
- 空欄・この節がない場合は省かない（「README 更新」行があれば、毎回 README を照合する）
- 「README」節の情報源のうち、リポジトリ内のファイルを並べたもの。情報源を増やしたら、ここにも加える

## 役割とスキル

| 役割 | スキル | 備考 |
|---|---|---|
| ブランチ作成 | `seabat-skills:create-feature-branch` | 自前のスキルを使う場合は、`seabat-skills:feature-workflow` の「ブランチ作成スキルとの約束事」（`estimate <要件>` / `create <ブランチ名>`）を満たすこと |
| ルール検査 | `seabat-skills:check-project-rule-compliance` | `--base <起点ブランチ>` を渡せる |
| リグレッション |  |  |
| README 更新 | `seabat-skills:update-readme` | 実行条件のパスは「README 更新のきっかけ」節に書く。`seabat-skills:doc-updater` が /feature-workflow の工程 9 で `--no-confirm` を付けて呼ぶ |
| PR 作成 | `seabat-skills:create-pr` | ユーザーの確認後のみ |

## 更新運用

| 区分 | 対象 |
|---|---|
| 直接更新してよい | 操作レシピ（`.claude/seabat-skills/operate-android-app/recipe.md`、`.claude/seabat-skills/operate-ios-app/recipe.md`） |
| 提案 → 承認が必要 | `.claude/rules/*.md`、本ファイル |
| プラグインのスキル・エージェント | プロジェクトからは反映しない（`seabat-skills:apply-agent-doc-updates` は「プラグイン側で対応が必要」として返す） |
