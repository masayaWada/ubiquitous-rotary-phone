package JavaFXSample.javafx;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import dataClass.TitleInfo;
import fileControler.builder.TitleInfoBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.TitleInfoLoader;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import pathControler.GetPath;

/**
 * EditTitle画面のコントローラー
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditTitleController {
  @FXML
  private ListView<String> titleList;
  @FXML
  private Button deleteButton;

  public void initialize() throws IOException {
    titleList.addEventFilter(KeyEvent.KEY_PRESSED, this::listKey);
    IconCell.use(titleList, title -> title, title -> new LucideIcon("clapperboard"), () -> {
    });
    deleteButton.disableProperty().bind(titleList.getSelectionModel().selectedItemProperty().isNull());
    titleList.getItems().setAll(Titles.names());
  }

  @FXML
  private void addTitle() throws IOException {
    Optional<String> added = Titles.add();
    if (added.isPresent()) {
      titleList.getItems().setAll(Titles.names());
      titleList.getSelectionModel().select(added.get());
    }
  }

  @FXML
  private void deleteTitle() throws IOException {
    String title = titleList.getSelectionModel().getSelectedItem();
    int count = CharCssInfoLoader.charCssInfoLoader(title).size();
    if (!Dialogs.delete("「" + title + "」を削除しますか？" + (count == 0 ? "" : "\n登録したキャラクター " + count + " 人も消えます。"))) {
      return;
    }
    List<TitleInfo> titles = TitleInfoLoader.titleInfoLoader();
    titles.removeIf(t -> t.getTitle().equals(title));
    TitleInfoBuilder.itemInfoBuilder(titles);
    Files.deleteIfExists(Path.of(GetPath.getConfigPath(), "CharacterInfo", title + ".csv"));
    titleList.getItems().setAll(Titles.names());
  }

  private void listKey(KeyEvent event) {
    if (event.getCode() == KeyCode.DELETE) {
      deleteButton.fire();
    }
  }

  @FXML
  private void switchToSecondary() throws IOException {
    App.go("top");
  }
}
