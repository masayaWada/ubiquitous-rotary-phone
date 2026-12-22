package JavaFXSample.javafx;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import count.ByteCounter;
import dataClass.CharInfo;
import dataClass.ItemInfo;
import fileControler.builder.HtmlBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import fileControler.text.TextFileStore;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.StackPane;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import pathControler.GetPath;

/**
 * EditFile画面のコントローラー。左に文章、右に色を付けた表示を出す
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditFileController implements App.Editing {
  private static final int LIMIT = 2048;
  /** 表示を閉じたら、次のファイルでも閉じておく */
  private static boolean previewOpened = true;

  @FXML
  private Label pathLabel;
  @FXML
  private Label stateLabel;
  @FXML
  private Label strQuantityLabel;
  @FXML
  private ToggleButton previewButton;
  @FXML
  private Button saveButton;
  @FXML
  private SplitPane splitPane;
  @FXML
  private TextArea textArea01;
  @FXML
  private StackPane previewPane;
  @FXML
  private WebView webView;

  private final PauseTransition previewDelay = new PauseTransition(Duration.millis(150));
  private Path file;
  private String savedText;
  private List<CharInfo> characters;

  public void initialize() throws IOException {
    ItemInfo item = Session.getFile();
    file = Path.of(GetPath.getConfigPath(), "TextFolder", item.getFilePath());
    pathLabel.setText(item.getFileName());
    characters = CharCssInfoLoader.charCssInfoLoader(
        FolderInfoLoader.folderInfoLoader(Session.getProject().getProjectInfoPath()).getAnimeTitle());
    savedText = TextFileStore.read(file);
    textArea01.setText(savedText);

    previewDelay.setOnFinished(event -> renderPreview());
    webView.setContextMenuEnabled(false);
    webView.getEngine().getLoadWorker().stateProperty().addListener((o, before, after) -> renderPreview());
    webView.getEngine().loadContent(HtmlBuilder.page());
    previewButton.setSelected(previewOpened);
    showPreview();

    textChanged();
    stateLabel.setText("");
    textArea01.textProperty().addListener((o, before, after) -> textChanged());
    App.watch(this);
    Platform.runLater(textArea01::requestFocus);
  }

  private void textChanged() {
    int quantity = ByteCounter.getByte(textArea01.getText(), "Shift_JIS");
    strQuantityLabel.setText(quantity + " / " + LIMIT + " Byte");
    strQuantityLabel.getStyleClass().removeAll("count-over", "count-near", "count-ok");
    strQuantityLabel.getStyleClass()
        .add(quantity >= LIMIT ? "count-over" : quantity >= 1638 ? "count-near" : "count-ok");

    boolean unsaved = hasUnsaved();
    saveButton.setDisable(!unsaved);
    stateLabel.setText(unsaved ? "未保存の変更あり" : "保存済み");
    previewDelay.playFromStart();
  }

  @FXML
  private void showPreview() {
    previewOpened = previewButton.isSelected();
    if (!previewOpened) {
      splitPane.getItems().remove(previewPane);
    } else if (!splitPane.getItems().contains(previewPane)) {
      splitPane.getItems().add(previewPane);
      splitPane.setDividerPositions(0.5);
    }
  }

  /** 中身だけを入れ替えるので、書いている間もスクロールの位置が変わらない */
  private void renderPreview() {
    if (webView.getEngine().getLoadWorker().getState() == Worker.State.SUCCEEDED) {
      webView.getEngine().executeScript(HtmlBuilder.updateScript(textArea01.getText(), characters));
    }
  }

  @Override
  public boolean hasUnsaved() {
    return !textArea01.getText().equals(savedText);
  }

  @Override
  public boolean save() throws IOException {
    TextFileStore.write(file, textArea01.getText());
    savedText = textArea01.getText();
    textChanged();
    return true;
  }

  @FXML
  private void fileSaveStart() throws IOException {
    save();
    textArea01.requestFocus();
  }

  @FXML
  private void switchToSecondary() throws IOException {
    App.go("top");
  }
}
