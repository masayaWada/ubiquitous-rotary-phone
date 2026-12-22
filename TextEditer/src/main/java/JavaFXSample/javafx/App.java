package JavaFXSample.javafx;

import java.io.IOException;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.layout.Region;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * JavaFX App
 * @since 1.0.0
 * @author wadamasaya
 */
public class App extends Application {

  // 更新した場合は pom.xml の version とあわせて変更する
  static final String VERSION = "1.2.0";
  private static final BooleanSupplier NOTHING_UNSAVED = () -> false;

  private static final String STYLE = App.class.getResource("app.css").toExternalForm();
  private static Scene scene;
  /** 編集中の文章に、保存していない変更があるか */
  private static BooleanSupplier unsaved = NOTHING_UNSAVED;

  /** TOP画面を表示する */
  @Override
  public void start(Stage stage) {
    Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> showError(error));
    try {
      show(stage);
    } catch (Exception e) {
      showError(e);
      Platform.exit();
    }
  }

  static void show(Stage stage) throws IOException {
    scene = new Scene(loadFXML("init"), 900, 640);
    scene.getStylesheets().add(STYLE);
    stage.setScene(scene);
    stage.setMinWidth(760);
    stage.setMinHeight(520);
    stage.setTitle("TextEditer ver" + VERSION);
    stage.setOnCloseRequest(event -> {
      if (!confirmDiscard("このまま閉じると")) {
        event.consume();
      }
    });
    stage.show();
  }

  /** 引数のfxmlを画面にセットする(拡張子なし) */
  static void setRoot(String fxml) throws IOException {
    scene.setRoot(loadFXML(fxml));
  }

  static void watchUnsaved(BooleanSupplier check) {
    unsaved = check == null ? NOTHING_UNSAVED : check;
  }

  /** 保存していない変更があれば確認する。続けてよければ true */
  static boolean confirmDiscard(String action) {
    if (!unsaved.getAsBoolean()) {
      return true;
    }
    Alert alert = styled(new Alert(AlertType.NONE, "", ButtonType.OK, ButtonType.CANCEL), "save");
    alert.setTitle("変更が保存されておりません！");
    alert.setContentText("変更した内容が保存されておりません。\n" + action + "、変更した内容が失われてしまいますが\nそれでもよろしいですか。");
    return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
  }

  static void showInfo(String message) {
    Alert alert = styled(new Alert(AlertType.INFORMATION), "info");
    alert.setHeaderText(null);
    alert.setContentText(message);
    alert.showAndWait();
  }

  private static void showError(Throwable error) {
    error.printStackTrace();
    Throwable cause = error;
    while (cause.getCause() != null) {
      cause = cause.getCause();
    }
    Alert alert = styled(new Alert(AlertType.ERROR), "info");
    alert.setHeaderText("処理を完了できませんでした。");
    alert.setContentText(cause.toString());
    alert.showAndWait();
  }

  private static void useFont(Parent root) {
    root.setStyle("-fx-font-family: '" + FontChoice.NAME + "';");
  }

  /** 日本語が読みやすい書体のうち、このPCにある最初のもの(画面の準備ができてから調べる) */
  private static class FontChoice {
    static final String NAME = Stream.of("Yu Gothic UI", "Meiryo UI", "Meiryo", "Hiragino Sans", "Noto Sans CJK JP")
        .filter(Font.getFamilies()::contains).findFirst().orElse("System");
  }

  /** ダイアログの見た目を画面とそろえる */
  static <T extends Dialog<?>> T styled(T dialog, String icon) {
    DialogPane pane = dialog.getDialogPane();
    pane.getStylesheets().add(STYLE);
    pane.getStyleClass().addAll("root", "brand");
    // 長い文が「…」で切れないよう、文に合わせて高さを決める
    pane.setPrefWidth(480);
    pane.setMinHeight(Region.USE_PREF_SIZE);
    useFont(pane);
    dialog.setGraphic(new LucideIcon(icon));
    ((LucideIcon) dialog.getGraphic()).setSize(26);
    if (scene != null && scene.getWindow() != null && scene.getWindow().isShowing()) {
      dialog.initOwner(scene.getWindow());
    }
    return dialog;
  }

  private static Parent loadFXML(String fxml) throws IOException {
    Parent root = new FXMLLoader(App.class.getResource("fxml/" + fxml + ".fxml")).load();
    useFont(root);
    return root;
  }

  public static void main(String[] args) {
    launch(App.class, args);
  }
}
