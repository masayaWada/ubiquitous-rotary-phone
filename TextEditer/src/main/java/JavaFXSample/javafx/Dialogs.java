package JavaFXSample.javafx;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import count.PageSplitter;
import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar.ButtonData;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * 入力・確認・お知らせのダイアログ
 * @since 1.3.0
 */
final class Dialogs {
  enum Answer {
    SAVE, DISCARD, CANCEL
  }

  static final ButtonType OK = new ButtonType("OK", ButtonData.OK_DONE);
  static final ButtonType DELETE = new ButtonType("削除する", ButtonData.OK_DONE);
  static final ButtonType SAVE = new ButtonType("保存する", ButtonData.YES);
  static final ButtonType DISCARD = new ButtonType("保存しない", ButtonData.NO);
  static final ButtonType CANCEL = new ButtonType("キャンセル", ButtonData.CANCEL_CLOSE);
  static final ButtonType CLOSE = new ButtonType("閉じる", ButtonData.CANCEL_CLOSE);

  private Dialogs() {
  }

  /**
   * 名前を入力してもらう
   * @param check 使えない名前なら理由を、使えるなら null を返す
   */
  static Optional<String> name(String title, String icon, String initial, Function<String, String> check) {
    return input(title, icon, new TextField(initial), check);
  }

  static Optional<String> password(String projectName) {
    return input("「" + projectName + "」のパスワードを入力してください。", "lock", new PasswordField(), value -> null);
  }

  private static Optional<String> input(String title, String icon, TextField field, Function<String, String> check) {
    Dialog<String> dialog = styled(new Dialog<>(), icon);
    dialog.setTitle("入力");
    dialog.setHeaderText(title);
    Label reason = new Label();
    reason.getStyleClass().add("error");
    reason.setMinHeight(18);
    dialog.getDialogPane().setContent(new VBox(8, field, reason));
    dialog.getDialogPane().getButtonTypes().addAll(OK, CANCEL);

    Button ok = (Button) dialog.getDialogPane().lookupButton(OK);
    Runnable validate = () -> {
      String message = field.getText().isBlank() ? "" : check.apply(field.getText());
      reason.setText(message == null ? "" : message);
      ok.setDisable(message != null);
    };
    field.textProperty().addListener((o, before, after) -> validate.run());
    validate.run();
    dialog.setOnShown(event -> Platform.runLater(() -> {
      field.requestFocus();
      field.selectAll();
    }));
    dialog.setResultConverter(button -> button == OK ? field.getText() : null);
    return dialog.showAndWait();
  }

  /** 削除の確認。Enter を続けて押しても消えないよう、最初に選ばれているのはキャンセル */
  static boolean delete(String message) {
    Alert alert = alert(AlertType.NONE, "trash", "削除の確認", message, DELETE, CANCEL);
    Button delete = (Button) alert.getDialogPane().lookupButton(DELETE);
    delete.setDefaultButton(false);
    delete.getStyleClass().add("danger");
    Button cancel = (Button) alert.getDialogPane().lookupButton(CANCEL);
    cancel.setDefaultButton(true);
    alert.setOnShown(event -> cancel.requestFocus());
    return alert.showAndWait().orElse(CANCEL) == DELETE;
  }

  static Answer unsaved() {
    ButtonType answer = alert(AlertType.NONE, "save", "保存の確認", "保存していない変更があります。保存しますか？", SAVE, DISCARD,
        CANCEL).showAndWait().orElse(CANCEL);
    return answer == SAVE ? Answer.SAVE : answer == DISCARD ? Answer.DISCARD : Answer.CANCEL;
  }

  /** 分けたページを 1 つずつコピーする。コピーしたページには印を付ける */
  static void pages(List<String> pages) {
    Dialog<ButtonType> dialog = styled(new Dialog<>(), "copy");
    dialog.setTitle("投稿用にコピー");
    dialog.setHeaderText(pages.size() + " ページに分けました。順に貼り付けてください。");
    VBox rows = new VBox(8);
    for (int i = 0; i < pages.size(); i++) {
      String page = pages.get(i);
      Button copy = new Button((i + 1) + " ページ目をコピー", new LucideIcon("copy"));
      copy.setId("page" + (i + 1));
      copy.setMinWidth(Region.USE_PREF_SIZE);
      Label begin = new Label(PageSplitter.bytes(page) + " Byte  " + page.strip().lines().findFirst().orElse(""));
      begin.getStyleClass().add("hint");
      HBox row = new HBox(10, copy, begin);
      row.setAlignment(Pos.CENTER_LEFT);
      copy.setOnAction(event -> {
        copy(page);
        copy.setText(copy.getText().replace("をコピー", "はコピー済み"));
      });
      rows.getChildren().add(row);
    }
    ScrollPane scroll = new ScrollPane(rows);
    scroll.setFitToWidth(true);
    scroll.setPrefViewportHeight(Math.min(pages.size() * 44, 330));
    dialog.getDialogPane().setContent(scroll);
    dialog.getDialogPane().getButtonTypes().add(CLOSE);
    dialog.showAndWait();
  }

  /** 選べるもの。選べないときは理由に関わらず押せなくする */
  record Choice(String id, String title, String description, boolean enabled) {
  }

  /** @return 選んだものの id */
  static Optional<String> choose(String title, String icon, String note, List<Choice> choices) {
    Dialog<String> dialog = styled(new Dialog<>(), icon);
    dialog.setTitle("選択");
    dialog.setHeaderText(title);
    VBox rows = new VBox(8);
    for (Choice choice : choices) {
      Label name = new Label(choice.title());
      name.getStyleClass().add("choice-title");
      Label description = new Label(choice.description());
      description.getStyleClass().add("hint");
      description.setWrapText(true);
      Button button = new Button(null, new VBox(3, name, description));
      button.setId(choice.id());
      button.setAccessibleText(choice.title());
      button.getStyleClass().add("choice");
      button.setMaxWidth(Double.MAX_VALUE);
      button.setDisable(!choice.enabled());
      button.setOnAction(event -> {
        dialog.setResult(choice.id());
        dialog.close();
      });
      rows.getChildren().add(button);
    }
    Label hint = new Label(note);
    hint.getStyleClass().add("hint");
    hint.setWrapText(true);
    hint.setMinHeight(Region.USE_PREF_SIZE);
    rows.getChildren().add(hint);
    dialog.getDialogPane().setContent(rows);
    dialog.getDialogPane().getButtonTypes().add(CANCEL);
    dialog.setResultConverter(button -> null);
    return dialog.showAndWait();
  }

  static void copy(String text) {
    ClipboardContent content = new ClipboardContent();
    content.putString(text);
    Clipboard.getSystemClipboard().setContent(content);
  }

  static void info(String message) {
    alert(AlertType.NONE, "info", "お知らせ", message, OK).showAndWait();
  }

  static void error(Throwable error) {
    error.printStackTrace();
    Throwable cause = error;
    while (cause.getCause() != null) {
      cause = cause.getCause();
    }
    alert(AlertType.NONE, "info", "エラー", "処理を完了できませんでした。\n" + cause, OK).showAndWait();
  }

  private static Alert alert(AlertType type, String icon, String title, String message, ButtonType... buttons) {
    Alert alert = styled(new Alert(type, "", buttons), icon);
    alert.setTitle(title);
    alert.setHeaderText(message);
    alert.setContentText(null);
    return alert;
  }

  private static <T extends Dialog<?>> T styled(T dialog, String icon) {
    DialogPane pane = dialog.getDialogPane();
    pane.getStylesheets().add(App.STYLE);
    pane.getStyleClass().addAll("root", "brand");
    App.useFont(pane);
    // 長い文が「…」で切れないよう、文に合わせて高さを決める
    pane.setPrefWidth(480);
    pane.setMinHeight(Region.USE_PREF_SIZE);
    LucideIcon graphic = new LucideIcon(icon);
    graphic.setSize(26);
    dialog.setGraphic(graphic);
    if (App.getScene() != null && App.getScene().getWindow() != null && App.getScene().getWindow().isShowing()) {
      dialog.initOwner(App.getScene().getWindow());
    }
    return dialog;
  }
}
