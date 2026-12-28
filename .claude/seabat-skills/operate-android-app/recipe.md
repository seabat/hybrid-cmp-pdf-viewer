# hybrid-cmp-pdf-viewer Android 操作レシピ

`seabat-skills:operate-android-app` の操作基準を前提に、このアプリ固有の起動手順・画面遷移・機能別の確認手順をまとめる。

## 起動手順（端末の決定 → ビルド・インストール → アプリ起動）

他のスキル（受け入れテスト・リグレッションテストなど）からも呼ばれる共通手順。
標準端末・物理端末の可否はプロファイルの「プラットフォーム」節の `android` の行に従う。

### 1. 端末を決める

1. `adb devices -l` で接続中の端末を確かめる
2. エミュレータが1台も起動していなければ、プロファイルの標準端末を起動する（`emulator -avd <標準端末> &`）。
   起動後は `adb wait-for-device` と `adb shell getprop sys.boot_completed` が `1` になるまで待つ
3. 候補が複数あって決められないときは、サブエージェントから呼ばれていれば止まって「要確認」を返す
4. 物理端末は `--device android` 指定時のみ使う
5. 端末が決まったら `export ANDROID_SERIAL=<serial>` で対象を1台に固定する

### 2. ビルド・インストール

- APK のパス: `androidApp/build/outputs/apk/debug/` 配下の `.apk`
- APK がビルド済みなら `adb install -r <APK のパス>` で入れる
- ない場合は `./gradlew :androidApp:installDebug > <ログファイル> 2>&1` でビルド・インストールし、
  ログは `BUILD SUCCESSFUL` / `BUILD FAILED` の行だけを読む

### 3. アプリを起動する

- アプリ ID: `dev.seabat.cmp.pdfviewer`
- 起動: `adb shell monkey -p dev.seabat.cmp.pdfviewer -c android.intent.category.LAUNCHER 1`

## 画面遷移マップ

未記入（操作して分かったことを書き足す）

## 機能別確認レシピ

未記入（操作して分かったことを書き足す）

## 操作の注意（このアプリで分かったこと）

未記入（操作して分かったことを書き足す）
