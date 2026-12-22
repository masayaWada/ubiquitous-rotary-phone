package JavaFXSample.javafx;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

import fileControler.create.ConfigSetup;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.TextInputControl;
import javafx.scene.image.Image;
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
  static final String VERSION = "1.5.0";
  static final String STYLE = App.class.getResource("app.css").toExternalForm();
  /** どこを選んでいても使えるキーと、押したことにするボタン */
  private static final Map<KeyCombination, String> KEYS = keys();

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
    stage.getIcons().add(new Image(App.class.getResourceAsStream("icon.png")));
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

  private static Map<KeyCombination, String> keys() {
    Map<KeyCombination, String> keys = new LinkedHashMap<>();
    keys.put(new KeyCodeCombination(KeyCode.LEFT, KeyCombination.ALT_DOWN), "#backButton");
    keys.put(new KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN), "#saveButton");
    keys.put(new KeyCodeCombination(KeyCode.F2), "#editFileNameButton");
    keys.put(new KeyCodeCombination(KeyCode.DELETE), "#deleteButton");
    keys.put(new KeyCodeCombination(KeyCode.UP, KeyCombination.ALT_DOWN), "#moveUpButton");
    keys.put(new KeyCodeCombination(KeyCode.DOWN, KeyCombination.ALT_DOWN), "#moveDownButton");
    keys.put(new KeyCodeCombination(KeyCode.PAGE_UP, KeyCombination.SHORTCUT_DOWN), "#previousButton");
    keys.put(new KeyCodeCombination(KeyCode.PAGE_DOWN, KeyCombination.SHORTCUT_DOWN), "#nextButton");
    keys.put(new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN, KeyCombination.SHIFT_DOWN),
        "#copyButton");
    for (int i = 0; i <= 9; i++) {
      KeyCode digit = KeyCode.valueOf("DIGIT" + i);
      keys.put(new KeyCodeCombination(digit, KeyCombination.SHORTCUT_DOWN), "#speech" + i);
      keys.put(new KeyCodeCombination(digit, KeyCombination.ALT_DOWN), "#name" + i);
    }
    return keys;
  }

  private static void shortcut(KeyEvent event) {
    // 文字の入力中の Delete は、文字を消すのに使う
    if (event.getCode() == KeyCode.DELETE && scene.getFocusOwner() instanceof TextInputControl) {
      return;
    }
    KEYS.forEach((key, id) -> {
      if (!event.isConsumed() && key.match(event) && scene.lookup(id) instanceof ButtonBase button) {
        event.consume();
        button.fire();
      }
    });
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

  /** 保存していない変更があれば、どうするかを聞く */
  static boolean canLeave() throws IOException {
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
