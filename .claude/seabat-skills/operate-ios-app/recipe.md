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

- バンドル ID: `dev.seabat.cmp.pdfviewr.HypbridCMPPDFViewer`（`iosApp/Configuration/Config.xcconfig` の `TEAM_ID` が空のときの値）
- 起動: `xcrun simctl launch "$UDID" dev.seabat.cmp.pdfviewr.HypbridCMPPDFViewer`

## 画面遷移マップ

| 画面 | 行き方 |
|---|---|
| トップ（PDF 一覧） | アプリ起動直後 |
| インフォメーション | トップの右上アイコン（`tapOn: "インフォメーション"`）。戻るは左上の `戻る` |

## 機能別確認レシピ

### 生体認証（Face ID）

1. Face ID を登録済みにする:
   `xcrun simctl spawn "$UDID" notifyutil -s com.apple.BiometricKit.enrollmentChanged 1 && xcrun simctl spawn "$UDID" notifyutil -p com.apple.BiometricKit.enrollmentChanged`
2. インフォメーション画面で「バージョン」の行をタップする（行にアクセシビリティ文字列がないので座標で押す。例 `tapOn: { point: "50%,17%" }`）
3. 顔の一致を送る: `xcrun simctl spawn "$UDID" notifyutil -p com.apple.BiometricKit_Sim.pearl.match`（不一致は `pearl.nomatch`）
4. 期待: アプリの「認証成功」ダイアログ（本文「認証に成功しました」、ボタン `OK`）が出る
- シミュレータ（iOS 27.2）では、アプリを入れ直しても Face ID の許可ダイアログ（`NSFaceIDUsageDescription` の文言）は出ない。文言の確認は実機で行う

### プライバシーポリシー

1. インフォメーション画面で「プライバシーポリシー」の行をタップする（座標で押す。例 `tapOn: { point: "50%,24%" }`）
2. 期待: Safari に切り替わり、`seabat.notion.site` のポリシーのページが開く（読み込みに数秒かかる。直後は黒い画面）

## 操作の注意（このアプリで分かったこと）

- インフォメーション画面の本文（Compose）は `inspect_screen` にテキストが出ない。内容の確認はスクリーンショットで行う（行は上から「バージョン」「プライバシーポリシー」）
- OS の Face ID 画面は `take_screenshot` に写らず、`inspect_screen` にも `a11y: "Face ID"` の要素が出るときと出ないときがある。確実に確かめるには
  `xcrun simctl spawn "$UDID" log show --last 1m --style compact --predicate 'subsystem CONTAINS "LocalAuthentication"'` の `FaceIdViewController ... viewDidAppear` で確かめる
- `open -a Simulator` が「Simulator という名前のアプリが見つからない」で失敗することがある（Simulator.app の場所が通常と異なる環境）。操作自体は Maestro / simctl でできる
