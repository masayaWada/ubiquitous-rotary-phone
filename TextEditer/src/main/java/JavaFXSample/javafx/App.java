package JavaFXSample.javafx;

import java.io.IOException;
import java.util.function.BooleanSupplier;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.ButtonType;
import javafx.stage.Stage;

/**
 * JavaFX App
 * @since 1.0.0
 * @author wadamasaya
 */
public class App extends Application {

  // 更新した場合は pom.xml の version とあわせて変更する
  static final String VERSION = "1.1.0";
  private static final BooleanSupplier NOTHING_UNSAVED = () -> false;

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
    scene = new Scene(loadFXML("init"), 640, 480);
    stage.setScene(scene);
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
    Alert alert = new Alert(AlertType.NONE, "", ButtonType.OK, ButtonType.CANCEL);
    alert.setTitle("変更が保存されておりません！");
    alert.setContentText("変更した内容が保存されておりません。\n" + action + "、変更した内容が失われてしまいますが\nそれでもよろしいですか。");
    return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
  }

  static void showInfo(String message) {
    Alert alert = new Alert(AlertType.INFORMATION);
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
    Alert alert = new Alert(AlertType.ERROR);
    alert.setHeaderText("処理を完了できませんでした。");
    alert.setContentText(cause.toString());
    alert.showAndWait();
  }

  private static Parent loadFXML(String fxml) throws IOException {
    return new FXMLLoader(App.class.getResource("fxml/" + fxml + ".fxml")).load();
  }

  public static void main(String[] args) {
    launch(App.class, args);
  }
}
