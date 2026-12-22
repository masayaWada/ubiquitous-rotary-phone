package JavaFXSample.javafx;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;

import count.PageSplitter;
import dataClass.CharInfo;
import dataClass.DreamName;
import dataClass.ItemInfo;
import fileControler.builder.HtmlBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.store.DreamNameStore;
import fileControler.text.TextFileStore;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Worker;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.SplitPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.web.WebView;
import javafx.util.Duration;
import pathControler.GetPath;

/**
 * EditFile画面のコントローラー。左に文章、右に色を付けた表示を出す
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditFileController implements App.Editing {
  private static final int LIMIT = PageSplitter.LIMIT;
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
  private VBox previewPane;
  @FXML
  private FlowPane sampleBox;
  @FXML
  private ScrollPane insertScroll;
  @FXML
  private FlowPane insertBox;
  @FXML
  private Button previousButton;
  @FXML
  private Button nextButton;
  @FXML
  private Button copyButton;
  @FXML
  private WebView webView;

  private final PauseTransition previewDelay = new PauseTransition(Duration.millis(150));
  private Path file;
  private String savedText;
  private List<CharInfo> characters;
  private List<DreamName> names;
  private ItemInfo previous;
  private ItemInfo next;

  public void initialize() throws IOException {
    ItemInfo item = Session.getFile();
    file = Path.of(GetPath.getConfigPath(), "TextFolder", item.getFilePath());
    pathLabel.setText(item.getFileName());
    characters = CharCssInfoLoader.charCssInfoLoader(
        FolderInfoLoader.folderInfoLoader(Session.getProject().getProjectInfoPath()).getAnimeTitle());
    names = DreamNameStore.load(Session.getProject().getFolderPath());
    findNeighbors(item);
    showInsertButtons();
    showSamples();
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
    int quantity = PageSplitter.bytes(textArea01.getText());
    int pages = quantity < LIMIT ? 1 : PageSplitter.split(textArea01.getText()).size();
    strQuantityLabel.setText(quantity + " / " + LIMIT + " Byte" + (pages > 1 ? "（" + pages + " ページ）" : ""));
    copyButton.setDisable(textArea01.getText().isBlank());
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
      webView.getEngine().executeScript(HtmlBuilder.updateScript(textArea01.getText(), characters, names));
    }
  }

  private void findNeighbors(ItemInfo item) throws IOException {
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader().stream()
        .filter(i -> i.getParentFolderPath().equals(item.getParentFolderPath())).toList();
    for (int i = 0; i < items.size(); i++) {
      if (items.get(i).getFilePath().equals(item.getFilePath())) {
        previous = i == 0 ? null : items.get(i - 1);
        next = i + 1 == items.size() ? null : items.get(i + 1);
      }
    }
    previousButton.setDisable(previous == null);
    nextButton.setDisable(next == null);
  }

  /** 名前変換の記号と、キャラのセリフの枠を入れるボタン */
  private void showInsertButtons() {
    for (int i = 0; i < names.size(); i++) {
      DreamName name = names.get(i);
      insertButton(new LucideIcon("user-pen"), name.label(), "name", i + 1,
          () -> textArea01.replaceSelection(name.symbol()));
    }
    if (!names.isEmpty()) {
      DreamName hero = names.get(0);
      insertButton(new Circle(6, DreamNameController.color(hero)), hero.label() + "「」", "speech", 0,
          () -> speech(hero.symbol()));
    }
    for (int i = 0; i < characters.size(); i++) {
      CharInfo character = characters.get(i);
      insertButton(new Circle(6, EditCharacterController.color(character)), character.getCharName() + "「」", "speech",
          i + 1, () -> speech(character.getCharName()));
    }
    Button register = new Button(names.isEmpty() ? "名前変換を登録" : "名前変換", new LucideIcon("user-pen"));
    register.setId("registerNameButton");
    register.getStyleClass().add("chip");
    register.setOnAction(event -> openDreamName());
    insertBox.getChildren().add(register);
    // キャラが多いときは 2 段まで見せて、残りはスクロールする
    insertBox.heightProperty().addListener((o, before, after) -> {
      double height = Math.min(after.doubleValue(), 74) + 2;
      insertScroll.setMinHeight(height);
      insertScroll.setPrefHeight(height);
    });
  }

  private void insertButton(Node mark, String text, String kind, int number, Runnable insert) {
    String key = number > 9 ? "" : (kind.equals("name") ? "Alt+" : "Ctrl+") + number;
    Button button = new Button(null, new KeyCaption(mark, text, key));
    button.setId(kind + number);
    button.setAccessibleText(text);
    button.setFocusTraversable(false);
    button.getStyleClass().add("chip");
    button.setOnAction(event -> {
      insert.run();
      textArea01.requestFocus();
    });
    insertBox.getChildren().add(button);
  }

  /** 「名前「」」を 1 行に入れ、カーソルを「」の中に置く。選んだ文があれば「」で囲む */
  private void speech(String name) {
    String text = textArea01.getText();
    int start = textArea01.getSelection().getStart();
    int end = textArea01.getSelection().getEnd();
    boolean lineHead = start == 0 || text.charAt(start - 1) == '\n';
    boolean lineEnd = end == text.length() || text.charAt(end) == '\n';
    String before = (lineHead ? "" : "\n") + name + "「" + textArea01.getSelectedText();
    textArea01.replaceSelection(before + "」" + (lineEnd ? "" : "\n"));
    textArea01.positionCaret(start + before.length());
  }

  /** 表示の上で仮の名前を変えられるようにする。変えた名前は次に開いたときも使う */
  private void showSamples() {
    sampleBox.setManaged(!names.isEmpty());
    sampleBox.setVisible(!names.isEmpty());
    for (int i = 0; i < names.size(); i++) {
      int index = i;
      TextField sample = new TextField(names.get(i).sample());
      sample.setId("sample" + (i + 1));
      sample.setPrefWidth(110);
      sample.textProperty().addListener((o, before, after) -> {
        names.set(index, names.get(index).withSample(after.strip()));
        try {
          DreamNameStore.save(Session.getProject().getFolderPath(), names);
        } catch (IOException e) {
          throw new UncheckedIOException(e);
        }
        previewDelay.playFromStart();
      });
      Label label = new Label(names.get(i).label());
      label.getStyleClass().add("field-label");
      HBox pair = new HBox(6, label, sample);
      pair.setAlignment(Pos.CENTER_LEFT);
      sampleBox.getChildren().add(pair);
    }
  }

  @FXML
  private void openDreamName() {
    try {
      DreamNameController.open("editFile");
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  @FXML
  private void copyForPost() {
    List<String> pages = PageSplitter.split(textArea01.getText());
    if (pages.size() > 1) {
      Dialogs.pages(pages);
    } else {
      Dialogs.copy(textArea01.getText());
      stateLabel.setText("コピーしました");
    }
  }

  @FXML
  private void openPrevious() throws IOException {
    openFile(previous);
  }

  @FXML
  private void openNext() throws IOException {
    openFile(next);
  }

  private void openFile(ItemInfo item) throws IOException {
    if (App.canLeave()) {
      Session.setFile(item);
      App.goWithoutCheck("editFile");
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
