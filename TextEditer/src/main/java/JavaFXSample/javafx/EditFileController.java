package JavaFXSample.javafx;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import count.ByteCounter;
import fileControler.load.PropertiesLoader;
import fileControler.text.TextFileStore;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import pathControler.GetPath;

/**
 * EditFile画面のコントローラー
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditFileController {
  /** 確認画面を開いている間の、保存前の文章。確認画面から戻ったときに使う */
  private static String draft;

  @FXML
  private VBox screen;
  @FXML
  private Label pathLabel;
  @FXML
  private Label strQuantityLabel;
  @FXML
  private TextArea textArea01;

  private Path file;

  public void initialize() throws IOException {
    String[] target = PropertiesLoader.tmpPathDataLoader();
    file = Path.of(GetPath.getConfigPath(), "TextFolder", target[0]);
    pathLabel.setText(target[1]);
    textArea01.setText(draft != null ? draft : TextFileStore.read(file));
    draft = null;

    strByteCount();
    textArea01.textProperty().addListener((o, before, after) -> strByteCount());
    screen.heightProperty().addListener((o, before, after) -> resizeScreen());
    App.watchUnsaved(this::isUnsaved);
  }

  static String getDraft() {
    return draft;
  }

  /** 一覧から開くときに呼ぶ。別のファイルの保存前の文章を持ち込まない */
  static void clearDraft() {
    draft = null;
  }

  @FXML
  private void switchToSecondary() throws IOException {
    if (App.confirmDiscard("このままTOP画面に戻ると")) {
      App.watchUnsaved(null);
      App.setRoot("top");
    }
  }

  @FXML
  private void switchToSentenceCheck() throws IOException {
    draft = textArea01.getText();
    App.setRoot("sentenceCheck");
  }

  private boolean isUnsaved() {
    try {
      return !Files.exists(file) || !textArea01.getText().equals(TextFileStore.read(file));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @FXML
  private void fileSaveStart() throws IOException {
    TextFileStore.write(file, textArea01.getText());
  }

  /** 入力したバイト数を、上限(2048)までの近さで色分けして表示する */
  private void strByteCount() {
    int strQuantity = ByteCounter.getByte(textArea01.getText(), "Shift_JIS");
    if (strQuantity >= 2048) {
      strQuantityLabel.setTextFill(Color.RED);
    } else if (strQuantity >= 1638) {
      strQuantityLabel.setTextFill(Color.ORANGE);
    } else {
      strQuantityLabel.setTextFill(Color.LIME);
    }
    strQuantityLabel.setText(strQuantity + "Byte");
  }

  private void resizeScreen() {
    // 高さ 480 のとき、画面の定義と同じ 370
    textArea01.setPrefHeight(screen.getHeight() * 37 / 48);
  }
}
