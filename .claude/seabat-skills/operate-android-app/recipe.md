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

| 画面 | 行き方 |
|---|---|
| トップ（PDF 一覧） | アプリ起動直後 |
| インフォメーション | トップの右上アイコン |
| オープンソースライセンス一覧 | インフォメーション画面の3行目「オープンソースライセンス」。戻るボタンの content-desc は「戻る」。行タップで本文ダイアログが出て、OK で閉じる。外部リンクは出ない。約153件 |

## 機能別確認レシピ

### 共有の受け取り（他アプリから PDF を開く）

- `am start` の `file://` は取り込まれない。content URI に `--grant-read-uri-permission` を付けても、shell では SecurityException になる
- 手順: `adb push` で PDF を端末に置く → `am start -a android.intent.action.VIEW_DOWNLOADS` で DocumentsUI の Downloads を開く
  → ファイルをタップ →「Open with」→ 本アプリ → 「Just once」
- 本アプリの表示名は「シンプルPDFビューア」（トップ画面のタイトル「PDF ビューア」とは別）
- 「Open with」は2回目以降、本アプリが選択済みで、「Open with シンプルPDFビューア」と「Just once」「Always」だけが出る。
  座標は `android layout` の JSON の `Just once` の `center` を読んで押す

### トップの PDF 一覧の削除

- 行を右から左へ `adb shell input swipe 1000 <y> 100 <y> 500` でスワイプする（SwipeToDismissBox）。長押し・タップはビューアが開くだけ

## 操作の注意（このアプリで分かったこと）

- スクロールが長い画面では、1回の Bash 呼び出しにスクロールと `layout` のループをまとめず、回数を区切る
  （120 秒のタイムアウトでバックグラウンドに回り、端末の操作が競合した）
- Mac の負荷が高くエミュレータが ANR になったら、「Close app」ではなく「Wait」を選ぶか、先に負荷を下げる（System UI の「Close app」で画面ロックになった）
  - ANR が消えないときは、エミュレータを `-no-snapshot-load` でコールドブートすると直った（ロック画面が出るので、ユーザーの解除が要る）
- `android layout`（uiautomator）を同時に2つ動かすと `already registered!` で落ちる
