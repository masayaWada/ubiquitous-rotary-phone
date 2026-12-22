package JavaFXSample.javafx;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;

import dataClass.CharInfo;
import dataClass.FileNote.Status;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.store.DreamNameStore;
import fileControler.store.FileNoteStore;
import fileControler.text.TextFileStore;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.ButtonBase;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.image.WritableImage;
import javafx.scene.input.Clipboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.scene.web.WebView;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

/** 実際の画面を動かして、流れどおりに使えることと、書いた文章が失われないことを確かめる */
class ScreenTest {
  private static final Charset MS932 = Charset.forName("MS932");

  // Windows では使用中のファイルが消せないことがあるので、後片付けはしない
  @TempDir(cleanup = CleanupMode.NEVER)
  Path dir;
  private Path config;
  private Stage stage;
  private final List<Timeline> answers = new ArrayList<>();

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
    put("CharacterInfo/軽音.csv", "唯,唯,TextColor01,#D92D20\r\n梓,梓,TextColor02,#1D5FD1\r\n");
    put("FileInfo.csv", "1話,作品A,p1/a.csv\r\n1話,作品A,p1/b.csv\r\n2話,作品A,p1/c.csv\r\n秘密,作品B,p2/d.csv\r\n");
    put("TextFolder/p1/a.csv", "唯「1,000円」\r\n");
    put("TextFolder/p1/b.csv", "二つ目\r\n");
    put("TextFolder/p1/c.csv", "三つ目\r\n");
    put("TextFolder/p2/d.csv", "秘密の話\r\n");
  }

  @AfterEach
  void close() throws Exception {
    fx(() -> {
      answers.forEach(Timeline::stop);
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
  void 古い文章を開いて書き足し_保存しても失われない() throws Exception {
    openA();
    fx(() -> {
      assertEquals(3, files().getItems().size());
      press("#editFileButton");
      assertEquals("唯「1,000円」\n", text().getText());
      assertTrue(button("#saveButton").isDisable());

      text().appendText("唯「追加, <です>」");
      assertEquals("未保存の変更あり", label("#stateLabel"));
      // 戻るときもウィンドウを閉じるときも確認が出て、取り消せば残る
      answer(null, Dialogs.CANCEL);
      press("#backButton");
      assertNotNull(text());
      answer(null, Dialogs.CANCEL);
      assertTrue(closeWindow().isConsumed());

      key(text(), KeyCode.S, true, false);
      assertEquals("保存済み", label("#stateLabel"));
      assertFalse(closeWindow().isConsumed());
      key(text(), KeyCode.LEFT, false, true);
      assertNull(text());
      return null;
    });
    assertEquals("唯「1,000円」\n唯「追加, <です>」", saved("p1/a.csv"));
    // 控えには元の中身が残っている
    try (var list = Files.list(dir)) {
      Path backup = list.filter(p -> p.getFileName().toString().startsWith("config-backup-")).findFirst().get();
      assertArrayEquals("唯「1,000円」\r\n".getBytes(MS932), Files.readAllBytes(backup.resolve("TextFolder/p1/a.csv")));
    }
  }

  @Test
  void 離れるときの確認で_保存するとしないを選べる() throws Exception {
    openA();
    fx(() -> {
      press("#editFileButton");
      text().setText("捨てる");
      answer(null, Dialogs.DISCARD);
      press("#backButton");
      assertNull(text());
      press("#editFileButton");
      assertEquals("唯「1,000円」\n", text().getText());
      text().setText("残す");
      answer(null, Dialogs.SAVE);
      press("#backButton");
      assertNull(text());
      return null;
    });
    assertEquals("残す", saved("p1/a.csv"));
  }

  @Test
  void 書いている横に色つきで表示され_しまえる() throws Exception {
    openA();
    fx(() -> {
      press("#editFileButton");
      text().setText("唯「おはよう！ 今日の会費は 1,000円 だよ」\n梓「先輩、昨日もそれ言ってました」\n\n　二人は部室のドアを開けた。\n\n唯「あれ、誰もいない？」");
      return null;
    });
    until(() -> "rgb(29, 95, 209)".equals(((WebView) node("#webView")).getEngine().executeScript(
        "document.querySelectorAll('p')[1] ? getComputedStyle(document.querySelectorAll('p')[1]).color : ''")));
    Thread.sleep(400);
    fx(() -> {
      capture("edit");
      double half = text().getWidth();
      press("#previewButton");
      layout();
      assertTrue(text().getWidth() > half * 1.8);
      capture("edit-wide");
      press("#previewButton");
      assertNotNull(node("#webView"));
      text().setText("あ".repeat(1024));
      assertEquals("2048 / 2048 Byte（2 ページ）", label("#strQuantityLabel"));
      assertTrue(node("#strQuantityLabel").getStyleClass().contains("count-over"));
      return null;
    });
  }

  @Test
  void 最初の作品から書き始めるまでが続けてできる() throws Exception {
    for (String name : new String[] { "ProjectInfo.csv", "FileInfo.csv", "TitleInfo.csv" }) {
      put(name, "");
    }
    fx(() -> {
      openTop();
      assertTrue(button("#editFileButton").isDisable() && button("#createFileButton").isDisable()
          && button("#projectInfoButton").isDisable());
      capture("empty");
      answer("新作, 続編", Dialogs.OK);
      press("#createProjectButton");
      assertEquals("新作, 続編", projects().getValue().getProjectName());
      answer("1話, 前編", Dialogs.OK);
      press("#createFileButton");
      assertEquals("", text().getText());
      assertEquals("1話, 前編", label("#pathLabel"));
      text().setText("書いた");
      press("#saveButton");
      press("#backButton");

      // 次に起動すると、同じプロジェクトが開いている
      stage.hide();
      openTop();
      assertEquals("新作, 続編", projects().getValue().getProjectName());
      assertEquals(1, files().getItems().size());
      return null;
    });
  }

  @Test
  void 一覧をキーで操作でき_同じ名前のファイルは選んだほうだけ消える() throws Exception {
    openA();
    fx(() -> {
      assertSame(files(), stage.getScene().getFocusOwner());
      files().getSelectionModel().select(1);
      answer(null, Dialogs.CANCEL);
      key(files(), KeyCode.DELETE, false, false);
      assertEquals(3, files().getItems().size());
      // 一覧以外を選んでいても Delete が効く
      button("#titleEditButton").requestFocus();
      answer(null, Dialogs.DELETE);
      key(button("#titleEditButton"), KeyCode.DELETE, false, false);
      assertEquals(2, files().getItems().size());

      files().getSelectionModel().select(1);
      answer("最終話", Dialogs.OK);
      // 一覧以外を選んでいても F2 が効く
      button("#titleEditButton").requestFocus();
      key(button("#titleEditButton"), KeyCode.F2, false, false);
      assertEquals("最終話", files().getSelectionModel().getSelectedItem().getFileName());
      key(files(), KeyCode.ENTER, false, false);
      assertEquals("三つ目\n", text().getText());
      return null;
    });
    assertTrue(Files.exists(config.resolve("TextFolder/p1/a.csv")));
    assertFalse(Files.exists(config.resolve("TextFolder/p1/b.csv")));
    assertEquals(3, ItemInfoLoader.itemInfoLoader().size());
  }

  @Test
  void 隠して保護したプロジェクトは_正しいパスワードのときだけ開ける() throws Exception {
    openA();
    fx(() -> {
      assertEquals("作**", projects().getConverter().toString(projects().getItems().get(1)));
      // 違うパスワード → お知らせ → 前のプロジェクトのまま
      answer("ちがう", Dialogs.OK);
      projects().getSelectionModel().select(1);
      return null;
    });
    until(() -> windowTitle("お知らせ"));
    fx(() -> {
      answer(null, Dialogs.OK);
      return null;
    });
    until(() -> projects().getValue() != null && projects().getValue().getProjectName().equals("作品A"));
    fx(() -> {
      assertEquals(3, files().getItems().size());
      answer("pw", Dialogs.OK);
      projects().getSelectionModel().select(1);
      return null;
    });
    until(() -> files().getItems().size() == 1);
    fx(() -> {
      press("#editFileButton");
      assertEquals("秘密の話\n", text().getText());
      press("#backButton");
      assertEquals("秘密", files().getItems().get(0).getFileName());
      // 次の起動では、保護したものは開かない
      stage.hide();
      openTop();
      assertNull(projects().getValue());
      assertTrue(files().getItems().isEmpty());
      return null;
    });
  }

  @Test
  void プロジェクトの設定と名前を変えられ_消すと中のファイルも消える() throws Exception {
    openA();
    fx(() -> {
      press("#projectInfoButton");
      capture("project");
      ((TextField) node("#nameTextField")).setText("作品B");
      press("#saveButton");
      assertEquals("同じ名前のプロジェクトがあります。", label("#reasonLabel"));
      ((TextField) node("#nameTextField")).setText("改題");
      ((CheckBox) node("#lockCheck")).setSelected(true);
      press("#saveButton");
      assertEquals("保護するときは、パスワードを入力してください。", label("#reasonLabel"));
      ((TextField) node("#contentPassTextField")).setText("abc");
      press("#saveButton");
      assertEquals("保存済み", label("#stateLabel"));
      press("#backButton");
      assertEquals("改題", projects().getValue().getProjectName());
      assertEquals(3, files().getItems().size());
      assertTrue(FolderInfoLoader.folderInfoLoader("p1.properties").getLockFlg());

      press("#projectInfoButton");
      answer(null, Dialogs.DELETE);
      press("#deleteProjectButton");
      assertNull(projects().getValue());
      return null;
    });
    assertEquals(1, ProjectInfoLoader.projectInfoLoader().size());
    assertEquals(1, ItemInfoLoader.itemInfoLoader().size());
    assertFalse(Files.exists(config.resolve("TextFolder/p1")));
    assertTrue(Files.exists(config.resolve("TextFolder/p2/d.csv")));
  }

  @Test
  @SuppressWarnings("unchecked")
  void キャラを続けて追加し_選んで名前と色を変えられる() throws Exception {
    openA();
    fx(() -> {
      press("#characterEditButton");
      ListView<CharInfo> list = (ListView<CharInfo>) node("#characterList");
      TextField name = (TextField) node("#charName");
      ColorPicker color = (ColorPicker) node("#colorpicker");
      assertEquals("軽音", ((ComboBox<String>) node("#comboBox1")).getValue());
      for (int i = 3; i <= 12; i++) {
        assertTrue(button("#addButton").isDisable());
        name.setText("キャラ" + i);
        name.fireEvent(new javafx.event.ActionEvent());
        assertEquals(i, list.getItems().size());
      }
      assertEquals(12, list.getItems().stream().map(CharInfo::getCssClassName).distinct().count());
      // 10 色を使い切ったら、使った数の少ない色に戻る
      assertEquals(10, list.getItems().stream().map(CharInfo::getCharColor).distinct().count());
      assertNotEquals(list.getItems().get(10).getCharColor(), list.getItems().get(11).getCharColor());

      name.setText("唯");
      assertTrue(button("#addButton").isDisable());
      assertEquals("同じ名前のキャラクターがいます。", label("#reasonLabel"));

      list.getSelectionModel().select(0);
      assertEquals(Color.web("#D92D20"), color.getValue());
      assertTrue(button("#changeButton").isDisable());
      list.requestFocus();
      key(list, KeyCode.F2, false, false);
      assertSame(name, stage.getScene().getFocusOwner());
      // 名前の入力中の Delete では、キャラは消えない(確認も出ない)
      key(name, KeyCode.DELETE, false, false);
      assertEquals(12, list.getItems().size());
      // Enter の表示は、いま効くほうのボタンにだけ付く
      assertFalse(button("#addButton").lookup(".key").isVisible());
      assertTrue(button("#changeButton").lookup(".key").isVisible());
      name.setText("ゆい");
      color.setValue(Color.web("#123456"));
      capture("character");
      press("#changeButton");
      assertEquals("ゆい", list.getSelectionModel().getSelectedItem().getCharName());

      press("#backButton");
      press("#titleEditButton");
      answer("a/b", null);
      press("#addButton");
      answer("新番組", Dialogs.OK);
      press("#addButton");
      assertEquals("新番組", ((ListView<String>) node("#titleList")).getSelectionModel().getSelectedItem());
      capture("title");
      return null;
    });
    CharInfo first = CharCssInfoLoader.charCssInfoLoader("軽音").get(0);
    assertEquals("ゆい ゆ TextColor01 #123456",
        String.join(" ", first.getCharName(), first.getCharInitial(), first.getCssClassName(), first.getCharColor()));
  }

  @Test
  void 名前変換を登録して_キーで書き_仮の名前で確かめられる() throws Exception {
    openA();
    fx(() -> {
      press("#editFileButton");
      text().clear();
      // 編集画面から登録に行き、同じ話に戻る
      answer(null, Dialogs.DISCARD);
      press("#registerNameButton");
      press("#addButton");
      nameField(0, ".label").setText("ダミー");
      press("#saveButton");
      assertEquals("記号を入力してください。本文に入れる文字です。", label("#reasonLabel"));
      nameField(0, ".label").setText("名前");
      nameField(0, ".symbol").setText("#名前#");
      nameField(0, ".sample").setText("さくら");
      nameField(1, ".symbol").setText("#名前#");
      press("#saveButton");
      assertEquals("同じ記号が 2 つあります。", label("#reasonLabel"));
      nameField(1, ".label").setText("名字");
      nameField(1, ".symbol").setText("#名字#");
      nameField(1, ".sample").setText("春野");
      key(nameField(1, ".sample"), KeyCode.S, true, false);
      assertEquals("保存済み", label("#stateLabel"));
      capture("names");
      press("#backButton");

      assertEquals("1話", label("#pathLabel"));
      text().clear();
      key(text(), KeyCode.DIGIT1, true, false);
      text().replaceSelection("おはよう、");
      key(text(), KeyCode.DIGIT1, false, true);
      assertEquals("唯「おはよう、#名前#」", text().getText());
      // 行の途中からは、改行して次のセリフを始める
      text().end();
      key(text(), KeyCode.DIGIT0, true, false);
      text().replaceSelection("おはよう！");
      assertEquals("唯「おはよう、#名前#」\n#名前#「おはよう！」", text().getText());
      assertEquals(text().getLength() - 1, text().getCaretPosition());
      // 選んだ文を囲む
      text().appendText("\nまた明日");
      text().selectRange(text().getLength() - 4, text().getLength());
      press("#speech2");
      assertTrue(text().getText().endsWith("\n梓「また明日」"));
      text().appendText("\n\n　二人は、#名字#家の前で別れた。");
      return null;
    });
    until(() -> "さくら「おはよう！」".equals(line(1)));
    fx(() -> {
      ((TextField) node("#sample1")).setText("エリザベート");
      return null;
    });
    until(() -> "エリザベート「おはよう！」".equals(line(1)) && "　二人は、春野家の前で別れた。".equals(line(4)));
    Thread.sleep(300);
    fx(() -> {
      capture("dream");
      press("#copyButton");
      assertEquals(text().getText(), Clipboard.getSystemClipboard().getString().replace("\r\n", "\n"));
      assertEquals("コピーしました", label("#stateLabel"));
      press("#saveButton");
      return null;
    });
    assertEquals("エリザベート", DreamNameStore.load("p1").get(0).sample());
  }

  @Test
  void 長い話はページに分けてコピーでき_前後の話へ移れる() throws Exception {
    openA();
    fx(() -> {
      press("#editFileButton");
      assertTrue(button("#previousButton").isDisable());
      text().setText("あ".repeat(900) + "\n\n" + "い".repeat(900) + "\n\n" + "う".repeat(100));
      assertEquals("3804 / 2048 Byte（2 ページ）", label("#strQuantityLabel"));
      List<String> copied = new ArrayList<>();
      Platform.runLater(() -> {
        DialogPane pane = Window.getWindows().stream().map(w -> w.getScene().getRoot())
            .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().get();
        for (String id : new String[] { "#page1", "#page2" }) {
          ((ButtonBase) pane.lookup(id)).fire();
          copied.add(Clipboard.getSystemClipboard().getString().replace("\r\n", "\n"));
        }
        try {
          capture(pane.getScene(), "dialog-pages");
        } catch (Exception e) {
          throw new IllegalStateException(e);
        }
        ((ButtonBase) pane.lookupButton(Dialogs.CLOSE)).fire();
      });
      press("#copyButton");
      assertEquals(List.of("あ".repeat(900), "い".repeat(900) + "\n\n" + "う".repeat(100)), copied);

      // 移るときも、保存していなければ聞く。取り消せば今の話のまま
      answer(null, Dialogs.CANCEL);
      press("#nextButton");
      assertEquals(1904, text().getLength());
      answer(null, Dialogs.SAVE);
      key(text(), KeyCode.PAGE_DOWN, true, false);
      assertEquals("二つ目\n", text().getText());
      press("#nextButton");
      assertTrue(button("#nextButton").isDisable());
      press("#previousButton");
      press("#previousButton");
      assertEquals(1904, text().getLength());
      return null;
    });
  }

  @Test
  @SuppressWarnings("unchecked")
  void 話を並べ替え_状態とメモを残せる() throws Exception {
    openA();
    fx(() -> {
      assertTrue(button("#moveUpButton").isDisable());
      files().getSelectionModel().select(2);
      ((ComboBox<Status>) node("#statusComboBox")).setValue(Status.POSTED);
      ((TextArea) node("#memoArea")).setText("伏線を回収\n次は梓の話");
      key(files(), KeyCode.UP, false, true);
      key(files(), KeyCode.UP, false, true);
      assertEquals("p1/c.csv", files().getItems().get(0).getFilePath());
      assertEquals(0, files().getSelectionModel().getSelectedIndex());
      assertTrue(button("#moveUpButton").isDisable());
      files().getSelectionModel().select(1);
      assertEquals("", ((TextArea) node("#memoArea")).getText());
      ((ComboBox<Status>) node("#statusComboBox")).setValue(Status.DONE);

      stage.hide();
      openTop();
      assertEquals("p1/c.csv", files().getItems().get(0).getFilePath());
      assertEquals("伏線を回収\n次は梓の話", ((TextArea) node("#memoArea")).getText());
      capture("top");
      return null;
    });
    assertEquals("秘密", ItemInfoLoader.itemInfoLoader().get(3).getFileName());
    fx(() -> {
      answer(null, Dialogs.DELETE);
      press("#deleteButton");
      return null;
    });
    assertEquals(java.util.Set.of("p1/a.csv"), FileNoteStore.load("p1").keySet());
  }

  @Test
  void 作品ファイルとテキストを_書き出して取り込める() throws Exception {
    Path file = dir.resolve("a.temii");
    Path text = dir.resolve("手持ち.txt");
    Files.write(text, "唯「やあ」".getBytes(MS932));
    List<Path> opening = new ArrayList<>(List.of(file));
    FilePicker.current = new FilePicker() {
      @Override
      Path saveWorkFile(String name) {
        assertEquals("作品A", name);
        return file;
      }

      @Override
      Path folder() {
        return dir;
      }

      @Override
      List<Path> open() {
        return opening;
      }
    };
    openA();
    fx(() -> {
      choose("#work");
      press("#exportButton");
      choose("#text");
      press("#exportButton");
      assertTrue(Files.exists(dir.resolve("作品A/03_2話.txt")));

      answer(null, Dialogs.OK);
      press("#importButton");
      assertEquals("作品A (2)", projects().getValue().getProjectName());
      // 元の作品には同じ名前の話が 2 つある
      assertEquals(List.of("1話", "1話 (2)", "2話"), files().getItems().stream().map(ItemInfo::getFileName).toList());

      opening.set(0, text);
      answer(null, Dialogs.OK);
      press("#importButton");
      assertEquals("手持ち", files().getSelectionModel().getSelectedItem().getFileName());
      press("#editFileButton");
      assertEquals("唯「やあ」", text().getText());
      press("#backButton");

      // 壊れたファイルでは何も変わらない
      Files.writeString(file, "x");
      opening.set(0, file);
      answer(null, Dialogs.OK);
      press("#importButton");
      assertEquals(3, projects().getItems().size());
      return null;
    });
    assertEquals(8, ItemInfoLoader.itemInfoLoader().size());
  }

  @Test
  void 窓を小さくしても_ボタンが切れない() throws Exception {
    openA();
    fx(() -> {
      for (String next : new String[] { null, "#editFileButton", "#projectInfoButton", "#characterEditButton",
          "#dreamNameButton" }) {
        if (next != null) {
          press(next);
        }
        root().applyCss();
        root().resize(784, 520);
        root().layout();
        for (Node button : root().lookupAll(".button")) {
          double right = button.localToScene(button.getBoundsInLocal()).getMaxX();
          assertTrue(right <= 784, next + " " + button + " " + right);
        }
        if (next != null) {
          press("#backButton");
        }
      }
      return null;
    });
  }

  // ---- 画面の操作 ----

  private TextField nameField(int row, String style) {
    return (TextField) ((Parent) node("#rowBox")).getChildrenUnmodifiable().get(row).lookup(style + ".text-field");
  }

  /** 色つき表示の n 行目(0 から) */
  private Object line(int n) {
    return ((WebView) node("#webView")).getEngine()
        .executeScript("document.querySelectorAll('p')[" + n + "] ? document.querySelectorAll('p')[" + n + "].textContent : ''");
  }

  private void put(String name, String text) throws Exception {
    Path file = config.resolve(name);
    Files.createDirectories(file.getParent());
    Files.write(file, text.getBytes(MS932));
  }

  private String saved(String name) throws Exception {
    return TextFileStore.read(config.resolve("TextFolder").resolve(name));
  }

  private void openTop() throws Exception {
    stage = new Stage();
    App.show(stage);
  }

  /** 起動して「作品A」を選ぶ */
  private void openA() throws Exception {
    fx(() -> {
      openTop();
      projects().getSelectionModel().select(0);
      return null;
    });
    until(() -> files().getItems().size() == 3);
  }

  private Parent root() {
    return stage.getScene().getRoot();
  }

  private void layout() {
    root().applyCss();
    root().layout();
  }

  private Node node(String selector) {
    layout();
    return root().lookup(selector);
  }

  @SuppressWarnings("unchecked")
  private ComboBox<ProjectInfo> projects() {
    return (ComboBox<ProjectInfo>) node("#projectNameComboBox");
  }

  @SuppressWarnings("unchecked")
  private ListView<ItemInfo> files() {
    return (ListView<ItemInfo>) node("#fileList");
  }

  private TextArea text() {
    return (TextArea) node("#textArea01");
  }

  private String label(String id) {
    return ((Label) node(id)).getText();
  }

  private ButtonBase button(String id) {
    return (ButtonBase) node(id);
  }

  private void press(String id) {
    assertFalse(button(id).isDisable(), id + " が押せない");
    button(id).fire();
  }

  private static void key(Node target, KeyCode code, boolean control, boolean alt) {
    Event.fireEvent(target, new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, control, alt, false));
  }

  private WindowEvent closeWindow() {
    WindowEvent event = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);
    stage.getOnCloseRequest().handle(event);
    return event;
  }

  private static boolean windowTitle(String title) {
    return Window.getWindows().stream().anyMatch(w -> w instanceof Stage s && title.equals(s.getTitle()));
  }

  /** 次に出るダイアログに答える。button が null なら、OK が押せないことを確かめて取り消す */
  private void answer(String input, ButtonType button) {
    Timeline timeline = new Timeline();
    answers.add(timeline);
    timeline.getKeyFrames().add(new KeyFrame(Duration.millis(50), e -> {
      for (Window window : Window.getWindows()) {
        if (window.getScene() != null && window.getScene().getRoot() instanceof DialogPane pane) {
          timeline.stop();
          for (Node n : pane.lookupAll(".text")) {
            assertFalse(((Text) n).getText().endsWith("..."), "文が途中で切れている");
          }
          if (input != null) {
            ((TextField) pane.lookup(".text-field")).setText(input);
          }
          try {
            capture(window.getScene(), button == null ? "dialog-input"
                : button == Dialogs.DELETE ? "dialog-delete" : button == Dialogs.SAVE ? "dialog-save" : "dialog");
          } catch (Exception error) {
            throw new IllegalStateException(error);
          }
          if (button == null) {
            assertTrue(pane.lookupButton(Dialogs.OK).isDisable());
          }
          ((ButtonBase) pane.lookupButton(button == null ? Dialogs.CANCEL : button)).fire();
          return;
        }
      }
    }));
    timeline.setCycleCount(Animation.INDEFINITE);
    timeline.play();
  }

  /** 書き出すものを選び、続けて出るお知らせを閉じる */
  private void choose(String id) {
    Platform.runLater(() -> {
      DialogPane pane = Window.getWindows().stream().map(w -> w.getScene().getRoot())
          .filter(DialogPane.class::isInstance).map(DialogPane.class::cast).findFirst().get();
      try {
        capture(pane.getScene(), "dialog-export");
      } catch (Exception e) {
        throw new IllegalStateException(e);
      }
      assertTrue(pane.getHeight() < 520, "選ぶ画面が縦に伸びすぎ: " + pane.getHeight());
      for (Node n : pane.lookupAll(".text")) {
        assertFalse(((Text) n).getText().endsWith("..."), "文が途中で切れている");
      }
      ButtonBase choice = (ButtonBase) pane.lookup(id);
      Platform.runLater(() -> answer(null, Dialogs.OK));
      choice.fire();
    });
  }

  /** 見た目を後から確かめられるよう、target/screens に画像を残す */
  private void capture(String name) throws Exception {
    capture(stage.getScene(), name);
  }

  private static void capture(Scene scene, String name) throws Exception {
    WritableImage image = scene.snapshot(null);
    int width = (int) image.getWidth();
    int height = (int) image.getHeight();
    BufferedImage out = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
    int[] pixels = new int[width * height];
    image.getPixelReader().getPixels(0, 0, width, height, javafx.scene.image.PixelFormat.getIntArgbInstance(), pixels,
        0, width);
    out.setRGB(0, 0, width, height, pixels, 0, width);
    Files.createDirectories(Path.of("target/screens"));
    ImageIO.write(out, "png", new File("target/screens/" + name + ".png"));
  }

  private static void until(Callable<Boolean> condition) throws Exception {
    boolean[] met = new boolean[1];
    for (int i = 0; i < 100 && !met[0]; i++) {
      Thread.sleep(50);
      fx(() -> {
        met[0] = condition.call();
        return null;
      });
    }
    assertTrue(met[0], "5 秒待っても、期待した状態にならない");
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
    try {
      done.get(60, TimeUnit.SECONDS);
    } catch (ExecutionException e) {
      if (e.getCause() instanceof AssertionError error) {
        throw error;
      }
      throw e;
    }
  }
}
