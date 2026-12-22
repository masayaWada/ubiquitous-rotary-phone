package JavaFXSample.javafx;

import java.io.IOException;
import java.util.stream.Stream;

import fileControler.create.ConfigSetup;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.TextInputControl;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.text.Font;
import javafx.stage.Stage;

/**
 * JavaFX App
 * @since 1.0.0
 * @author wadamasaya
 */
public class App extends Application {

  /** 保存していない変更が起きうる画面 */
  interface Editing {
    boolean hasUnsaved();

    /** @return 保存できたら true。入力に誤りがあれば false */
    boolean save() throws IOException;
  }

  // 更新した場合は pom.xml の version とあわせて変更する
  static final String VERSION = "1.3.0";
  static final String STYLE = App.class.getResource("app.css").toExternalForm();
  private static final KeyCombination BACK = new KeyCodeCombination(KeyCode.LEFT, KeyCombination.ALT_DOWN);
  private static final KeyCombination SAVE = new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN);

  private static Scene scene;
  private static Editing editing;

  @Override
  public void start(Stage stage) {
    Thread.currentThread().setUncaughtExceptionHandler((thread, error) -> Dialogs.error(error));
    try {
      show(stage);
    } catch (Exception e) {
      Dialogs.error(e);
      Platform.exit();
    }
  }

  static void show(Stage stage) throws IOException {
    ConfigSetup.prepare();
    Session.restore();
    editing = null;

    scene = new Scene(loadFXML("top"), 1080, 700);
    scene.getStylesheets().add(STYLE);
    scene.addEventFilter(KeyEvent.KEY_PRESSED, App::shortcut);
    stage.setScene(scene);
    stage.setMinWidth(800);
    stage.setMinHeight(560);
    stage.setTitle("TextEditer ver" + VERSION);
    stage.setOnCloseRequest(event -> {
      try {
        if (!canLeave()) {
          event.consume();
        }
      } catch (IOException e) {
        event.consume();
        Dialogs.error(e);
      }
    });
    stage.show();
  }

  /** どこを選んでいても使えるキー操作: Alt+← で戻る、Ctrl+S で保存、F2 で名前の変更、Delete で削除 */
  private static void shortcut(KeyEvent event) {
    String id = BACK.match(event) ? "#backButton" : SAVE.match(event) ? "#saveButton"
        : event.getCode() == KeyCode.F2 ? "#editFileNameButton"
        // 文字の入力中の Delete は、文字を消すのに使う
        : event.getCode() == KeyCode.DELETE && !(scene.getFocusOwner() instanceof TextInputControl) ? "#deleteButton"
        : null;
    Node button = id == null ? null : scene.lookup(id);
    if (button != null) {
      event.consume();
      ((Button) button).fire();
    }
  }

  /** 画面を移る。保存していない変更があれば先に確認し、取り消されたら移らない */
  static void go(String fxml) throws IOException {
    if (canLeave()) {
      goWithoutCheck(fxml);
    }
  }

  static void goWithoutCheck(String fxml) throws IOException {
    editing = null;
    scene.setRoot(loadFXML(fxml));
  }

  /** 開いた画面が、自分の変更を見張ってもらうために呼ぶ */
  static void watch(Editing screen) {
    editing = screen;
  }

  private static boolean canLeave() throws IOException {
    if (editing == null || !editing.hasUnsaved()) {
      return true;
    }
    return switch (Dialogs.unsaved()) {
      case SAVE -> editing.save();
      case DISCARD -> true;
      case CANCEL -> false;
    };
  }

  static Scene getScene() {
    return scene;
  }

  static void useFont(Parent root) {
    root.setStyle("-fx-font-family: '" + FontChoice.NAME + "';");
  }

  /** 日本語が読みやすい書体のうち、このPCにある最初のもの(画面の準備ができてから調べる) */
  private static class FontChoice {
    static final String NAME = Stream.of("Yu Gothic UI", "Meiryo UI", "Meiryo", "Hiragino Sans", "Noto Sans CJK JP")
        .filter(Font.getFamilies()::contains).findFirst().orElse("System");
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
