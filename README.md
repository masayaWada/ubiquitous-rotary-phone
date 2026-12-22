# てみぃエディター (TextEditer)

`名前「セリフ」` の台本形式で文章を書き、キャラごとの色を付けて確認する、パソコン用のエディターです。

- 作品(プロジェクト)ごとに文章をまとめる。パスワードでのロックと、名前の一部を隠す表示
- 入力したバイト数の表示(2048 バイトに近づくとオレンジ、超えると赤)
- キャラの名前と色の登録。確認画面で、セリフの行に色が付く

## 使い方(Windows)

GitHub Actions の `build` が作る `TextEditer-1.2.0-windows` を展開し、`TextEditer.exe` をダブルクリックします。Java は要りません。

1.0.1 までのデータは、以前の jar と同じ場所にある `config` フォルダを、`TextEditer.exe` と同じフォルダにコピーすると引き継げます。最初の起動のときに `config-backup-日時` に控えを取ります。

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
| `docs/superpowers/` | 1.1.0 の設計と計画 |

データは `config` に保存します。文章は UTF-8 で書き、1.0.1 までの Shift_JIS の文章も読めます。

アイコンは [Lucide](https://lucide.dev)(ISC License)です。`TextEditer/src/main/resources/JavaFXSample/javafx/lucide/` に図形のデータとライセンスがあります。色や余白は同じ場所の `app.css` で決めています。
