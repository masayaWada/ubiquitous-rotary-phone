package JavaFXSample.javafx;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import dataClass.DreamName;
import fileControler.store.DreamNameStore;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

/**
 * 名前変換の画面。読者が変えられる名前と、投稿先の記号を登録する
 * @since 1.4.0
 */
public class DreamNameController implements App.Editing {
  private static final String DEFAULT_COLOR = "#C11574";
  /** 開いた画面。戻るときに使う */
  private static String from = "top";

  @FXML
  private Label titleLabel;
  @FXML
  private Label stateLabel;
  @FXML
  private Button saveButton;
  @FXML
  private VBox rowBox;
  @FXML
  private Label reasonLabel;

  private final List<Row> rows = new ArrayList<>();
  private List<DreamName> saved;

  /** 1 つの名前の入力欄 */
  private final class Row {
    final TextField label = field("名前", "label");
    final TextField symbol = field("#名前#", "symbol");
    final TextField sample = field("さくら", "sample");
    final ColorPicker color = new ColorPicker();
    final HBox box;

    Row(DreamName name) {
      label.setText(name.label());
      symbol.setText(name.symbol());
      sample.setText(name.sample());
      color.setValue(DreamNameController.color(name));
      color.setStyle("-fx-color-label-visible: false;");
      color.setMinWidth(70);
      color.setPrefWidth(70);
      color.setTooltip(new Tooltip("この名前のセリフの色"));
      color.valueProperty().addListener(changed -> check());
      Button delete = new Button(null, new LucideIcon("trash"));
      delete.getStyleClass().addAll("danger", "delete-row");
      delete.setAccessibleText("この名前を外す");
      delete.setTooltip(new Tooltip("この名前を外す"));
      delete.setMinWidth(44);
      delete.setOnAction(event -> remove(this));
      box = new HBox(8, label, symbol, sample, color, delete);
    }

    private TextField field(String prompt, String style) {
      TextField field = new TextField();
      field.setPromptText("例: " + prompt);
      field.getStyleClass().add(style);
      field.setPrefWidth(100);
      HBox.setHgrow(field, Priority.ALWAYS);
      field.textProperty().addListener(changed -> check());
      return field;
    }

    DreamName value() {
      String name = label.getText().strip();
      return new DreamName(name.isEmpty() ? symbol.getText().strip() : name, symbol.getText().strip(),
          sample.getText().strip(), EditCharacterController.hex(color.getValue()));
    }

    boolean isEmpty() {
      return label.getText().isBlank() && symbol.getText().isBlank() && sample.getText().isBlank();
    }
  }

  static Color color(DreamName name) {
    return Color.web(name.color().matches("#[0-9A-Fa-f]{6}") ? name.color() : DEFAULT_COLOR);
  }

  static void open(String fromScreen) throws IOException {
    if (App.canLeave()) {
      from = fromScreen;
      App.goWithoutCheck("dreamName");
    }
  }

  public void initialize() throws IOException {
    titleLabel.setText("名前変換 - " + Session.getProject().getProjectName());
    saved = DreamNameStore.load(Session.getProject().getFolderPath());
    saved.forEach(name -> add(new Row(name)));
    if (saved.isEmpty()) {
      add(emptyRow());
    }
    check();
    stateLabel.setText("");
    App.watch(this);
  }

  private Row emptyRow() {
    return new Row(new DreamName("", "", "", DEFAULT_COLOR));
  }

  private void add(Row row) {
    rows.add(row);
    rowBox.getChildren().add(row.box);
  }

  private void remove(Row row) {
    rows.remove(row);
    rowBox.getChildren().remove((Node) row.box);
    check();
  }

  @FXML
  private void addRow() {
    Row row = emptyRow();
    add(row);
    row.label.requestFocus();
  }

  private List<DreamName> values() {
    return rows.stream().filter(row -> !row.isEmpty()).map(Row::value).toList();
  }

  private void check() {
    if (saved == null) {
      return;
    }
    reasonLabel.setText("");
    saveButton.setDisable(!hasUnsaved());
    stateLabel.setText(hasUnsaved() ? "未保存の変更あり" : "保存済み");
  }

  @Override
  public boolean hasUnsaved() {
    return !values().equals(saved);
  }

  @Override
  public boolean save() throws IOException {
    Set<String> symbols = new HashSet<>();
    for (Row row : rows) {
      if (row.isEmpty()) {
        continue;
      }
      if (row.symbol.getText().isBlank()) {
        return refuse("記号を入力してください。本文に入れる文字です。", row);
      }
      if (!symbols.add(row.symbol.getText().strip())) {
        return refuse("同じ記号が 2 つあります。", row);
      }
    }
    saved = values();
    DreamNameStore.save(Session.getProject().getFolderPath(), saved);
    check();
    return true;
  }

  private boolean refuse(String reason, Row row) {
    reasonLabel.setText(reason);
    row.symbol.requestFocus();
    return false;
  }

  @FXML
  private void saveNames() throws IOException {
    save();
  }

  @FXML
  private void switchToSecondary() throws IOException {
    App.go(from);
  }
}
