# てみぃエディター (TextEditer)

夢小説を書くための、パソコン用のエディターです。`名前「セリフ」` の台本形式で書き、キャラごとの色と、読者が変えた名前での見え方を確かめられます。

- 名前変換: 投稿先の記号を登録し、ボタンやキーで本文に入れる。書いている横に、仮の名前に置き換えて表示する
- 投稿用のコピー: 2048 バイト以上なら、切れ目のよいところでページに分ける
- 話の並べ替え、下書き・完成・投稿済みの印、話ごとのメモ
- 書き出しと取り込み: 作品をまるごと 1 つのファイル(`.temii`)にして、バックアップや別の PC への引っ越しに使える。普通のテキスト(`.txt`)でも書き出し・取り込みができる
- 作品(プロジェクト)ごとに文章をまとめる。パスワードでのロックと、名前の一部を隠す表示
- 入力したバイト数の表示(2048 バイトに近づくとオレンジ、超えると赤)
- キャラの名前と色の登録。書いている横に、セリフの行に色を付けて表示する

## 使い方

[Releases](https://github.com/masayaWada/ubiquitous-rotary-phone/releases) から取ってきます。Java は要りません。

- Windows: `TextEditer.exe` をダブルクリック(ファイルはこれ 1 つ)。初回だけ準備に少し時間がかかります
- Linux: 展開して `TextEditer/bin/TextEditer` を実行

書いた文章の場所(`config` フォルダ):

- Windows: `TextEditer.exe` の隣に `config` があればそこ、なければ「ドキュメント」の `TextEditer`
- Linux: `TextEditer` フォルダの中

以前の版のデータは、古いアプリの `config` フォルダを上の場所にコピーすると引き継げます。Windows では、以前の `TextEditer` フォルダの `TextEditer.exe` を新しいものに置き換えるだけでも使えます。1.0.1 までのデータは、最初の起動のときに `config-backup-日時` に控えを取ります。

| キー | 動き |
|---|---|
| Ctrl+S | 保存 |
| Alt+← | 前の画面に戻る |
| Ctrl+PgUp / Ctrl+PgDn | 前の話 / 次の話 |
| Alt+1〜9 | 名前変換の記号を入れる |
| Ctrl+0 / Ctrl+1〜9 | 主人公 / キャラの `名前「」` を入れる(選んだ文は「」で囲む) |
| Ctrl+Shift+C | 投稿用にコピー |
| Alt+↑ / Alt+↓ | 一覧で選んだ話の順番を変える |
| Enter / F2 / Delete | 一覧で選んだファイルを編集 / 名前を変更 / 削除 |

## 開発

Java 25 と Maven が必要です。

```bash
cd TextEditer
mvn javafx:run   # 起動
mvn verify       # テストと、これだけで動く jar の作成(target/TextEditer-jar-with-dependencies.jar)
```

画面のない Linux では `xvfb-run -a mvn verify` とします。版の番号は `TextEditer/pom.xml` と `App.java` の 2 か所です。

| パス | 内容 |
|---|---|
| `TextEditer/src/main/java/JavaFXSample/javafx/` | 画面ごとの処理 |
| `TextEditer/src/main/resources/JavaFXSample/javafx/` | 画面の定義(FXML)とアイコン |
| `TextEditer/src/main/java/fileControler/` | 文章・一覧・控えの読み書き |
| `TextEditer/windows/` | Windows の exe を 1 つにまとめる処理。中身は `%LOCALAPPDATA%\TextEditer\app` に展開して起動する |
| `docs/superpowers/` | 1.1.0 の設計と計画 |

データは `config` に保存します。文章は UTF-8 で書き、1.0.1 までの Shift_JIS の文章も読めます。

アイコンは [Lucide](https://lucide.dev)(ISC License)です。`TextEditer/src/main/resources/JavaFXSample/javafx/lucide/` に図形のデータとライセンスがあります。色や余白は同じ場所の `app.css` で決めています。
