# ubiquitous-rotary-phone

「てみぃエディター」を作るために用意したリポジトリです。中身は JavaFX の練習用のアプリ（`ComeKanri`）で、1 株の価値を計算する画面の試作が入っています。

## 中身

| パス | 内容 |
|---|---|
| `ComeKanri/pom.xml` | Maven の設定（Java 11、JavaFX 13） |
| `ComeKanri/src/main/java/JavaFXSample/javafx/` | `App`（起動と画面の切り替え）と、2 つの画面のコントローラー |
| `ComeKanri/src/main/resources/JavaFXSample/javafx/` | 画面の定義（FXML）。最初の画面と、株主価値・財産価値・負債・発行株数を入れて 1 株の価値を出す画面 |

計算は「(株主価値 + 財産価値 - 負債) ÷ 発行株数」です（`SecondaryController.java`）。

## 動かし方

```bash
cd ComeKanri
mvn javafx:run
```

`ComeKanri/target/`（ビルドの成果物）と `.DS_Store` もコミットされています。
