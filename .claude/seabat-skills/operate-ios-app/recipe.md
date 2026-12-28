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
  `build/ios/Build/Products/Debug-iphonesimulator/iosApp.app` がビルド済みで、コードに変更がなければビルドを省く
- インストール: `xcrun simctl install "$UDID" build/ios/Build/Products/Debug-iphonesimulator/iosApp.app`

### 3. アプリを起動する

- バンドル ID: `dev.seabat.cmp.pdfviewr.HypbridCMPPDFViewer`（`iosApp/Configuration/Config.xcconfig` の `TEAM_ID` が空のときの値）
- 起動: `xcrun simctl launch "$UDID" dev.seabat.cmp.pdfviewr.HypbridCMPPDFViewer`

## 画面遷移マップ

未記入（操作して分かったことを書き足す）

## 機能別確認レシピ

未記入（操作して分かったことを書き足す）

## 操作の注意（このアプリで分かったこと）

未記入（操作して分かったことを書き足す）
