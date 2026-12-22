package JavaFXSample.javafx;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.text.TextFileStore;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeView;
import javafx.scene.image.WritableImage;
import javafx.scene.web.WebView;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

/** 実際の画面を動かして、書いた文章が失われないことを確かめる */
class ScreenTest {
  private static final Charset MS932 = Charset.forName("MS932");

  // Windows では表示中の HTML が消せないことがあるので、後片付けの失敗は無視する
  @TempDir(cleanup = org.junit.jupiter.api.io.CleanupMode.NEVER)
  Path dir;
  private Path config;
  private Stage stage;
  private Timeline answering;

  @BeforeAll
  static void startToolkit() throws Exception {
    CompletableFuture<Void> started = new CompletableFuture<>();
    Platform.startup(() -> started.complete(null));
    started.get(30, TimeUnit.SECONDS);
    Platform.setImplicitExit(false);
  }

  /** 1.0.1 が Windows で保存した形のデータ */
  @BeforeEach
  void oldData() throws Exception {
    config = dir.resolve("config");
    System.setProperty("texteditor.config", config.toString());
    put("ProjectInfo.csv", "作品A,p1,p1.properties\r\n作品B,p2,p2.properties\r\n");
    put("FolderInfo/p1.properties", "AnimeTitle=\\u8EFD\\u97F3\r\n");
    put("FolderInfo/p2.properties", "HiddenFlg=true\r\nLockFlg=true\r\nContentPassword=pw\r\n");
    put("TitleInfo.csv", "軽音,軽音.csv\r\n");
    put("CharacterInfo/軽音.csv", "唯,唯,TextColor01,#FF0000\r\n梓,梓,TextColor02,#2563EB\r\n");
    put("FileInfo.csv", "1話,作品A,p1/a.csv\r\n1話,作品A,p1/b.csv\r\n2話,作品A,p1/c.csv\r\n秘密,作品B,p2/d.csv\r\n");
    put("TextFolder/p1/a.csv", "唯「1,000円」\r\n");
    put("TextFolder/p1/b.csv", "二つ目\r\n");
    put("TextFolder/p1/c.csv", "三つ目\r\n");
    put("TextFolder/p2/d.csv", "秘密の話\r\n");
  }

  @AfterEach
  void close() throws Exception {
    fx(() -> {
      App.watchUnsaved(null);
      if (answering != null) {
        answering.stop();
      }
      if (stage != null) {
        stage.hide();
      }
      return null;
    });
  }

  @Test
  void 版の番号がpomと同じ() {
    assertEquals(System.getProperty("pom.version"), App.VERSION);
  }

  @Test
  void 古い文章を開いて_確認画面から戻っても_保存しても失われない() throws Exception {
    fx(() -> {
      openTop();
      projects().getSelectionModel().select(0);
      openFile(1);
      assertEquals("唯「1,000円」\n", text().getText());

      text().appendText("唯「追加, <です>」");
      click("eye");
      String html = Files.readString(config.resolve("SentenceCheck/tmp.html"));
      assertTrue(html.contains("<main class=\"TextColor01\">唯「追加, &lt;です&gt;」</main>"), html);
      click("arrow-left");
      assertEquals("唯「1,000円」\n唯「追加, <です>」", text().getText());

      // 保存していないので、戻ろうとすると確認が出る。取り消せば残る
      answer(null, ButtonType.CANCEL);
      click("arrow-left");
      assertNotNull(text());
      // ウィンドウを閉じるときも同じ
      answer(null, ButtonType.CANCEL);
      WindowEvent event = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);
      stage.getOnCloseRequest().handle(event);
      assertTrue(event.isConsumed());

      click("save");
      click("arrow-left");
      assertNull(text());
      return null;
    });
    assertEquals("唯「1,000円」\n唯「追加, <です>」", TextFileStore.read(config.resolve("TextFolder/p1/a.csv")));
    // 控えには元の中身が残っている
    try (var list = Files.list(dir)) {
      Path backup = list.filter(p -> p.getFileName().toString().startsWith("config-backup-")).findFirst().get();
      assertArrayEquals("唯「1,000円」\r\n".getBytes(MS932), Files.readAllBytes(backup.resolve("TextFolder/p1/a.csv")));
    }
  }

  @Test
  void 文字数は入力した分がすぐに反映される() throws Exception {
    fx(() -> {
      openTop();
      projects().getSelectionModel().select(0);
      openFile(2);
      text().setText("あ".repeat(1024));
      assertEquals("2048Byte", ((Label) node("#strQuantityLabel")).getText());
      return null;
    });
  }

  @Test
  void 同じ名前のファイルは選んだほうだけ消える() throws Exception {
    fx(() -> {
      openTop();
      projects().getSelectionModel().select(0);
      tree().getFocusModel().focus(2);
      answer(null, ButtonType.OK);
      press("#deleteFileButton");
      assertEquals(2, tree().getRoot().getChildren().size());
      return null;
    });
    assertTrue(Files.exists(config.resolve("TextFolder/p1/a.csv")));
    assertFalse(Files.exists(config.resolve("TextFolder/p1/b.csv")));
    assertEquals(3, ItemInfoLoader.itemInfoLoader().size());
  }

  @Test
  void プロジェクトを消すと中のファイルも一覧からすべて消える() throws Exception {
    fx(() -> {
      openTop();
      projects().getSelectionModel().select(0);
      press("#projectInfoButton");
      answer(null, ButtonType.OK);
      click("trash");
      assertNotNull(tree());
      return null;
    });
    assertEquals(1, ProjectInfoLoader.projectInfoLoader().size());
    assertEquals(1, ItemInfoLoader.itemInfoLoader().size());
    assertFalse(Files.exists(config.resolve("TextFolder/p1")));
    assertTrue(Files.exists(config.resolve("TextFolder/p2/d.csv")));
  }

  @Test
  void 隠してロックしたプロジェクトは_正しいパスワードのときだけ開ける() throws Exception {
    fx(() -> {
      openTop();
      assertEquals("作**", projects().getItems().get(1));
      answer("ちがう", ButtonType.OK);
      projects().getSelectionModel().select(1);
      assertTrue(tree().getRoot().getChildren().isEmpty());

      answer("pw", ButtonType.OK);
      projects().getSelectionModel().select(1);
      assertEquals(1, tree().getRoot().getChildren().size());
      openFile(1);
      assertEquals("秘密の話\n", text().getText());

      // 戻ってからも、続けて操作できる
      click("arrow-left");
      assertEquals(1, tree().getRoot().getChildren().size());
      openFile(1);
      assertEquals("秘密の話\n", text().getText());
      return null;
    });
  }

  @Test
  void 新しいプロジェクトとファイルを作れて_カンマ入りの名前も使える() throws Exception {
    fx(() -> {
      openTop();
      answer("新作, 続編", ButtonType.OK);
      press("#createProjectButton");
      projects().getSelectionModel().select(2);
      answer("1話, 前編", ButtonType.OK);
      press("#createFileButton");
      assertEquals("1話, 前編", tree().getRoot().getChildren().get(0).getValue());
      openFile(1);
      assertEquals("", text().getText());
      return null;
    });
    assertEquals("新作, 続編", ProjectInfoLoader.projectInfoLoader().get(2).getProjectName());
  }

  @Test
  void ほかの画面も開けて_窓の高さに合わせて広がる() throws Exception {
    fx(() -> {
      openTop();
      for (String button : new String[] { "#titleEditButton", "#characterEditButton" }) {
        press(button);
        assertNull(tree());
        click("arrow-left");
        assertNotNull(tree());
      }
      projects().getSelectionModel().select(0);
      openFile(1);
      root().applyCss();
      root().resize(900, 640);
      root().layout();
      double width = text().getWidth();
      double height = text().getHeight();
      root().resize(1100, 940);
      root().layout();
      assertEquals(width + 200, text().getWidth(), 1);
      assertEquals(height + 300, text().getHeight(), 1);
      return null;
    });
  }

  @Test
  void 確認画面でキャラの色が付く_各画面の画像も残す() throws Exception {
    fx(() -> {
      stage = new Stage();
      App.show(stage);
      capture("init");
      press("#startButton");
      projects().getSelectionModel().select(0);
      tree().getSelectionModel().select(1);
      answer(null, ButtonType.CANCEL);
      press("#deleteFileButton");
      capture("top");
      press("#projectInfoButton");
      capture("project");
      click("arrow-left");
      press("#titleEditButton");
      capture("title");
      click("arrow-left");
      press("#characterEditButton");
      root().applyCss();
      ((ComboBox<?>) node("#comboBox1")).getSelectionModel().select(0);
      capture("character");
      click("arrow-left");
      openFile(1);
      text().setText("唯「おはよう！ 今日の会費は 1,000円 だよ」\n梓「先輩、昨日もそれ言ってました」\n\n　二人は部室のドアを開けた。\n\n唯「あれ、誰もいない？」");
      capture("edit");
      click("eye");
      return null;
    });
    String color = null;
    for (int i = 0; i < 50 && color == null; i++) {
      Thread.sleep(200);
      CompletableFuture<Object> result = new CompletableFuture<>();
      Platform.runLater(() -> {
        try {
          result.complete(((WebView) node("#webView")).getEngine().executeScript(
              "document.readyState == 'complete' && document.querySelector('.TextColor01')"
                  + " ? getComputedStyle(document.querySelector('.TextColor01')).color : ''"));
        } catch (Throwable e) {
          result.completeExceptionally(e);
        }
      });
      String value = String.valueOf(result.get(10, TimeUnit.SECONDS));
      color = value.isEmpty() ? null : value;
    }
    assertEquals("rgb(255, 0, 0)", color);
    Thread.sleep(500);
    fx(() -> {
      capture("preview");
      return null;
    });
  }

  // ---- 画面の操作 ----

  /** 見た目を後から確かめられるよう、target/screens に画像を残す */
  private void capture(String name) throws Exception {
    capture(stage.getScene(), name);
  }

  private static void capture(Scene scene, String name) throws Exception {
    WritableImage image = scene.snapshot(null);
    int width = (int) image.getWidth();
    int height = (int) image.getHeight();
    BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    for (int y = 0; y < height; y++) {
      for (int x = 0; x < width; x++) {
        out.setRGB(x, y, image.getPixelReader().getArgb(x, y));
      }
    }
    Files.createDirectories(Path.of("target/screens"));
    ImageIO.write(out, "png", new File("target/screens/" + name + ".png"));
  }

  private void put(String name, String text) throws Exception {
    Path file = config.resolve(name);
    Files.createDirectories(file.getParent());
    Files.write(file, text.getBytes(MS932));
  }

  private void openTop() throws Exception {
    stage = new Stage();
    App.show(stage);
    press("#startButton");
  }

  private void openFile(int row) {
    tree().getFocusModel().focus(row);
    press("#editFileButton");
    assertNotNull(text());
  }

  private Parent root() {
    return stage.getScene().getRoot();
  }

  private Node node(String selector) {
    return root().lookup(selector);
  }

  @SuppressWarnings("unchecked")
  private ComboBox<String> projects() {
    // 選んだことの通知は、一度描かれた後でないと出ない
    root().applyCss();
    return (ComboBox<String>) node("#projectNameComboBox");
  }

  @SuppressWarnings("unchecked")
  private TreeView<String> tree() {
    return (TreeView<String>) node("#fileNameTreeView");
  }

  private TextArea text() {
    return (TextArea) node("#textArea01");
  }

  private void press(String id) {
    ((Button) node(id)).fire();
  }

  /** アイコンの名前でボタンを探して押す */
  private void click(String icon) {
    root().applyCss();
    root().layout();
    for (Node n : root().lookupAll(".button")) {
      if (n instanceof Button b && b.getGraphic() instanceof LucideIcon graphic && icon.equals(graphic.getName())) {
        b.fire();
        return;
      }
    }
    fail(icon + " のボタンがない");
  }

  /** 次に出るダイアログに答える */
  private void answer(String input, ButtonType button) {
    answering = new Timeline();
    Timeline timeline = answering;
    timeline.getKeyFrames().add(new KeyFrame(Duration.millis(50), e -> {
      for (Window window : Window.getWindows()) {
        if (window.getScene() != null && window.getScene().getRoot() instanceof DialogPane pane) {
          timeline.stop();
          for (Node n : pane.lookupAll(".text")) {
            assertFalse(((Text) n).getText().endsWith("..."), "文が途中で切れている");
          }
          try {
            capture(window.getScene(), "dialog-" + (input == null ? "confirm" : "input"));
          } catch (Exception error) {
            throw new IllegalStateException(error);
          }
          if (input != null) {
            ((TextField) pane.lookup(".text-field")).setText(input);
          }
          ((Button) pane.lookupButton(button)).fire();
          return;
        }
      }
    }));
    timeline.setCycleCount(Animation.INDEFINITE);
    timeline.play();
  }

  /** JavaFX のスレッドで動かす。ボタンの処理の中で起きたエラーも失敗にする */
  private static void fx(Callable<Void> action) throws Exception {
    CompletableFuture<Void> done = new CompletableFuture<>();
    Platform.runLater(() -> {
      Thread.currentThread().setUncaughtExceptionHandler((t, e) -> done.completeExceptionally(e));
      try {
        done.complete(action.call());
      } catch (Throwable e) {
        done.completeExceptionally(e);
      }
    });
    done.get(60, TimeUnit.SECONDS);
  }
}
