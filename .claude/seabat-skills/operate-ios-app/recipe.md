# hybrid-cmp-pdf-viewer iOS 操作レシピ

`seabat-skills:operate-ios-app` の操作基準を前提に、このアプリ固有の起動手順・画面遷移・機能別の確認手順をまとめる。

## 起動手順（端末の決定 → ビルド → インストール → アプリ起動）

他のスキル（受け入れテスト・リグレッションテストなど）からも呼ばれる共通手順。
標準端末・物理端末の可否はプロファイルの「プラットフォーム」節の `ios` の行に従う。

### 1. 端末を決める

1. `seabat-skills:operate-ios-app` の「デバイス選択」の手順に従う
   - `xcrun simctl list devices booted` で起動中のシミュレータを先に確かめる
   - 0台ならプロファイルの標準端末を `xcrun simctl boot "<標準端末>"` で起動する
   - 対象を決めてから `open -a Simulator` で前面化する
2. 物理端末は `--device ios` 指定時のみ使う
3. 決まった UDID を `UDID=<udid>` として以降のコマンドで使う

### 2. ビルド・インストール

- ビルド:

  ```bash
  xcodebuild -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Debug \
    -destination "id=$UDID" -derivedDataPath build/ios build > <ログファイル> 2>&1
  ```

  ログは `** BUILD SUCCEEDED **` / `** BUILD FAILED **` の行だけを読む。
  `build/ios/Build/Products/Debug-iphonesimulator/HypbridCMPPDFViewer.app` がビルド済みで、コードに変更がなければビルドを省く
- インストール: `xcrun simctl install "$UDID" build/ios/Build/Products/Debug-iphonesimulator/HypbridCMPPDFViewer.app`
  （.app の名前は `iosApp.app` ではなく `HypbridCMPPDFViewer.app`）

### 3. アプリを起動する

- バンドル ID: `dev.seabat.cmp.pdfviewer`（`iosApp/Configuration/Config.xcconfig` の `TEAM_ID` が空のときの値）
- 起動: `xcrun simctl launch "$UDID" dev.seabat.cmp.pdfviewer`

## 画面遷移マップ

| 画面 | 行き方 |
|---|---|
| トップ（PDF 一覧） | アプリ起動直後 |
| インフォメーション | トップの右上アイコン（`tapOn: "インフォメーション"`）。戻るは左上の `戻る` |
| オープンソースライセンス | インフォメーション画面の3行目 `tapOn: { point: "50%,31%" }`（行は上から バージョン 18% / プライバシーポリシー 24% / オープンソースライセンス 31%） |

- ライセンス画面や PDF ビューアの戻るは、左上の矢印 `{ point: "7%,11%" }`

## 機能別確認レシピ

### 生体認証（Face ID）

1. Face ID を登録済みにする:
   `xcrun simctl spawn "$UDID" notifyutil -s com.apple.BiometricKit.enrollmentChanged 1 && xcrun simctl spawn "$UDID" notifyutil -p com.apple.BiometricKit.enrollmentChanged`
2. インフォメーション画面で「バージョン」の行をタップする（行にアクセシビリティ文字列がないので座標で押す。例 `tapOn: { point: "50%,18%" }`）
3. 顔の一致を送る: `xcrun simctl spawn "$UDID" notifyutil -p com.apple.BiometricKit_Sim.pearl.match`（不一致は `pearl.nomatch`）
4. 期待: アプリの「認証成功」ダイアログ（本文「認証に成功しました」、ボタン `OK`）が出る
- シミュレータ（iOS 27.2）では、アプリを入れ直しても Face ID の許可ダイアログ（`NSFaceIDUsageDescription` の文言）は出ない。文言の確認は実機で行う

### プライバシーポリシー

1. インフォメーション画面で「プライバシーポリシー」の行をタップする（座標で押す。例 `tapOn: { point: "50%,24%" }`）
2. 期待: Safari に切り替わり、`seabat.notion.site` のポリシーのページが開く（読み込みに数秒かかる。直後は黒い画面）

### オープンソースライセンス

1. インフォメーション画面の3行目をタップする（`tapOn: { point: "50%,31%" }`）
2. 一覧は約153件で、アルファベット順（大文字小文字を区別しない）。`swipe: { start: "50%,85%", end: "50%,20%", duration: 300 }` の1回で約6件進む。
   Koin は約12〜13回、kotlinx-coroutines は約14回、Lifecycle は約15回、終端（WindowManager Core）は約25回
3. 行タップでライセンス本文のダイアログが出る（OK は `{ point: "87%,92%" }`）。外部リンクは出ない

### PDF の追加・共有

- 確認用データ: `~/Library/Developer/CoreSimulator/Devices/$UDID/data/Containers/Shared/AppGroup/*/File Provider Storage/` の3つのディレクトリすべてに
  `[test]xxx.pdf` を置くと、ファイル App の「この iPhone 内」に出る（確認用 PDF は `/usr/share/doc/bash/rbash.pdf` が使える）
- 追加: 「+」（トップ右上 `{ point: "81%,11%" }`）のピッカーは5〜10秒白いまま →「ブラウズ」→「この iPhone 内」→ 1個目 `{ point: "18%,28%" }`
- 共有: `launchApp: { appId: com.apple.DocumentsApp, stopApp: false }` → ブラウズ → `longPressOn`（1個目 `18%,26%` / 2個目 `50%,26%` / 3個目 `82%,26%`）
  → メニューの「共有」→ 共有シートの左端「シンプルPDFビューア」`{ point: "17%,49%" }`。
  シートが開いた直後の `tapOn: "共有"` は「見つからない」で失敗することがあるので、スクリーンショットで確認する
- テストデータの削除: 一覧の行を `swipe: { start: "90%,22%", end: "10%,22%" }`（長押しはビューアが開く）。
  ファイル側は `rm -f "${D:?}/${d:?}/File Provider Storage/[test]xxx.pdf"` の形

## 操作の注意（このアプリで分かったこと）

- インフォメーション画面の本文（Compose）は `inspect_screen` にテキストが出ない。内容の確認はスクリーンショットで行う（行は上から「バージョン」「プライバシーポリシー」）
- OS の Face ID 画面は `take_screenshot` に写らず、`inspect_screen` にも `a11y: "Face ID"` の要素が出るときと出ないときがある。確実に確かめるには
  `xcrun simctl spawn "$UDID" log show --last 1m --style compact --predicate 'subsystem CONTAINS "LocalAuthentication"'` の `FaceIdViewController ... viewDidAppear` で確かめる
- `open -a Simulator` が「Simulator という名前のアプリが見つからない」で失敗することがある（Simulator.app の場所が通常と異なる環境）。操作自体は Maestro / simctl でできる
- `point` のパーセントは整数のみ（`"7%,10.5%"` は `For input string` で失敗する）
- 本文はすべて Compose なので `inspect_screen` に出ない。確認はスクリーンショットで行う。Safari から戻るときは左上の「◀ アプリ名」を `{ point: "15%,4%" }` で押す
- `xcrun simctl spawn "$UDID" defaults write` で `[` を含む値は `"'[test]legacy.pdf'"` のように単引用符で囲む（囲まないと `Could not parse` で失敗する）
- アプリが NSUserDefaults のキーを消したかは `defaults read` ではなく、コンテナの `Library/Preferences/dev.seabat.cmp.pdfviewer.plist` を
  `plutil -p` で、起動の約 10 秒後に確かめる（`defaults read` は cfprefsd のキャッシュで古い値を返し、ディスクへの反映も数秒〜十数秒遅れる）
- 旧キーを前提として作るときは、アプリ終了中に `xcrun simctl spawn "$UDID" defaults write dev.seabat.cmp.pdfviewer <key> ...` で書く。
  `pdf_count` は `-int`、`pdf_0_createdAt` と `pdf_0_size` は `-string`（数値だと読み込まれない）。
  コンテナの plist ファイルへ直接書く方法は cfprefsd のキャッシュに反映されずアプリが読まないので使わない
- Safari が前面に残っていると `simctl launch` だけではアプリが前面に出ないことがある。最初に `launchApp` を `stopApp: true` で起動し直す
