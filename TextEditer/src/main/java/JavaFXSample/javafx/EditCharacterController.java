package JavaFXSample.javafx;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import dataClass.CharInfo;
import fileControler.builder.CharCssInfoBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;

/**
 * EditCharacter画面のコントローラー
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditCharacterController {
  /** 白い背景でも読める色。新しいキャラに順に割り当てる */
  private static final List<String> COLORS = List.of("#D92D20", "#1D5FD1", "#1A7F45", "#B54708", "#7A3FC4", "#C11574",
      "#0E7490", "#6B5B00", "#475467", "#8B3A2B");

  @FXML
  private ComboBox<String> comboBox1;
  @FXML
  private TextField charName;
  @FXML
  private ColorPicker colorpicker;
  @FXML
  private Label reasonLabel;
  @FXML
  private Button addButton;
  @FXML
  private Button changeButton;
  @FXML
  private Button deleteButton;
  @FXML
  private ListView<CharInfo> characterList;
  @FXML
  private Label emptyLabel;

  public void initialize() throws IOException {
    characterList.addEventFilter(KeyEvent.KEY_PRESSED, this::listKey);
    IconCell.use(characterList, CharInfo::getCharName, c -> new Circle(7, color(c)), () -> charName.requestFocus());
    comboBox1.getItems().setAll(Titles.names());
    comboBox1.valueProperty().addListener((o, before, after) -> loadCharacters(null));
    characterList.getSelectionModel().selectedItemProperty().addListener((o, before, after) -> {
      if (after != null) {
        charName.setText(after.getCharName());
        colorpicker.setValue(color(after));
      }
      check();
    });
    charName.textProperty().addListener((o, before, after) -> check());
    colorpicker.valueProperty().addListener((o, before, after) -> check());

    // 開いているプロジェクトのタイトルを選んでおく
    String title = Session.getProject() == null ? ""
        : FolderInfoLoader.folderInfoLoader(Session.getProject().getProjectInfoPath()).getAnimeTitle();
    if (comboBox1.getItems().contains(title)) {
      comboBox1.setValue(title);
    } else {
      comboBox1.getSelectionModel().selectFirst();
    }
    loadCharacters(null);
  }

  static Color color(CharInfo character) {
    try {
      return Color.web(character.getCharColor());
    } catch (IllegalArgumentException e) {
      return Color.BLACK;
    }
  }

  private void loadCharacters(String select) {
    try {
      characterList.getItems().setAll(CharCssInfoLoader.charCssInfoLoader(comboBox1.getValue()));
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    characterList.getSelectionModel().clearSelection();
    emptyLabel.setText(comboBox1.getValue() == null ? "先に、上の「タイトルを追加」で作品のタイトルを登録してください。"
        : "まだキャラクターがいません。名前と色を決めて「追加」を押してください。");
    charName.clear();
    colorpicker.setValue(Color.web(COLORS.stream().min(Comparator.comparingLong(
        c -> characterList.getItems().stream().filter(i -> c.equalsIgnoreCase(i.getCharColor())).count())).get()));
    for (CharInfo character : characterList.getItems()) {
      if (character.getCharName().equals(select)) {
        characterList.getSelectionModel().select(character);
      }
    }
    check();
  }

  /** いま押せるボタンだけを有効にする */
  private void check() {
    CharInfo selected = characterList.getSelectionModel().getSelectedItem();
    String name = charName.getText().strip();
    boolean usable = comboBox1.getValue() != null && !name.isEmpty();
    CharInfo same = characterList.getItems().stream().filter(c -> c.getCharName().equals(name)).findFirst()
        .orElse(null);
    addButton.setDisable(!usable || same != null);
    changeButton.setDisable(!usable || selected == null || same != null && same != selected
        || name.equals(selected.getCharName()) && hex(colorpicker.getValue()).equalsIgnoreCase(selected.getCharColor()));
    deleteButton.setDisable(selected == null);
    // 名前の欄の Enter は、キャラを選んでいれば変更、いなければ追加になる
    ((KeyCaption) addButton.getGraphic()).showKey(selected == null);
    ((KeyCaption) changeButton.getGraphic()).showKey(selected != null);
    reasonLabel.setText(same != null && same != selected ? "同じ名前のキャラクターがいます。" : "");
  }

  static String hex(Color c) {
    return String.format("#%02X%02X%02X", Math.round(c.getRed() * 255), Math.round(c.getGreen() * 255),
        Math.round(c.getBlue() * 255));
  }

  private void save(List<CharInfo> characters) throws IOException {
    CharCssInfoBuilder.charCssInfoBuilder(characters, comboBox1.getValue());
  }

  private CharInfo entered(String cssClassName) {
    String name = charName.getText().strip();
    return new CharInfo(name, name.substring(0, 1), cssClassName, hex(colorpicker.getValue()));
  }

  /** まだ使われていない一番小さい番号のCSSクラス名(TextColor01 から) */
  static String unusedCssClassName(List<CharInfo> characters) {
    for (int num = 1;; num++) {
      String name = String.format("TextColor%02d", num);
      if (characters.stream().noneMatch(c -> name.equals(c.getCssClassName()))) {
        return name;
      }
    }
  }

  @FXML
  private void addCharacter() throws IOException {
    List<CharInfo> characters = new ArrayList<>(characterList.getItems());
    characters.add(entered(unusedCssClassName(characters)));
    save(characters);
    // 続けて次のキャラを入力できるようにする
    loadCharacters(null);
    characterList.scrollTo(characters.size() - 1);
    charName.requestFocus();
  }

  @FXML
  private void editCharacter() throws IOException {
    CharInfo selected = characterList.getSelectionModel().getSelectedItem();
    CharInfo changed = entered(selected.getCssClassName());
    List<CharInfo> characters = new ArrayList<>(characterList.getItems());
    characters.set(characters.indexOf(selected), changed);
    save(characters);
    loadCharacters(changed.getCharName());
  }

  @FXML
  private void deleteCharacter() throws IOException {
    CharInfo selected = characterList.getSelectionModel().getSelectedItem();
    if (Dialogs.delete("「" + selected.getCharName() + "」を削除しますか？")) {
      List<CharInfo> characters = new ArrayList<>(characterList.getItems());
      characters.remove(selected);
      save(characters);
      loadCharacters(null);
    }
  }

  /** 名前の欄で Enter: 新しい名前なら追加、選んだキャラを直しているなら変更 */
  @FXML
  private void enterName() {
    (characterList.getSelectionModel().getSelectedItem() == null ? addButton : changeButton).fire();
  }

  private void listKey(KeyEvent event) {
    if (event.getCode() == KeyCode.F2 && !deleteButton.isDisable()) {
      charName.requestFocus();
      charName.selectAll();
    }
  }

  @FXML
  private void addTitle() throws IOException {
    Optional<String> added = Titles.add();
    if (added.isPresent()) {
      comboBox1.getItems().setAll(Titles.names());
      comboBox1.setValue(added.get());
      charName.requestFocus();
    }
  }

  @FXML
  private void switchToSecondary() throws IOException {
    App.go("top");
  }
}
