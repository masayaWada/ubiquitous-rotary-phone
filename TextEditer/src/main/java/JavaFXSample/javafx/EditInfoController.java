package JavaFXSample.javafx;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Optional;

import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import dataClass.ProjectProperty;
import fileControler.builder.FolderInfoBuilder;
import fileControler.builder.ItemInfoBuilder;
import fileControler.builder.ProjectInfoBuilder;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.store.DreamNameStore;
import fileControler.store.FileNoteStore;
import javafx.beans.Observable;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;
import pathControler.GetPath;

/**
 * EditInfo画面のコントローラー。プロジェクトの設定
 * @since 1.0.0
 * @author wadamasaya
 */
public class EditInfoController implements App.Editing {
  @FXML
  private Label stateLabel;
  @FXML
  private Button saveButton;
  @FXML
  private TextField nameTextField;
  @FXML
  private ComboBox<String> comboBox1;
  @FXML
  private TextField upPassTextField;
  @FXML
  private CheckBox hiddenCheck;
  @FXML
  private CheckBox lockCheck;
  @FXML
  private TextField contentPassTextField;
  @FXML
  private Label reasonLabel;

  private ProjectInfo project;
  /** 最後に保存した内容 */
  private List<Object> saved;

  public void initialize() throws IOException {
    project = Session.getProject();
    ProjectProperty property = FolderInfoLoader.folderInfoLoader(project.getProjectInfoPath());
    comboBox1.setConverter(new StringConverter<>() {
      @Override
      public String toString(String title) {
        return title == null || title.isEmpty() ? "（なし）" : title;
      }

      @Override
      public String fromString(String text) {
        return text;
      }
    });
    loadTitles();
    nameTextField.setText(project.getProjectName());
    comboBox1.setValue(property.getAnimeTitle());
    upPassTextField.setText(property.getUploadPassword());
    hiddenCheck.setSelected(property.getHiddenFlg());
    lockCheck.setSelected(property.getLockFlg());
    contentPassTextField.setText(property.getContentPassword());
    contentPassTextField.disableProperty().bind(lockCheck.selectedProperty().not());
    saved = values();

    for (Observable value : new Observable[] { nameTextField.textProperty(), comboBox1.valueProperty(),
        upPassTextField.textProperty(), hiddenCheck.selectedProperty(), lockCheck.selectedProperty(),
        contentPassTextField.textProperty() }) {
      value.addListener(changed -> check());
    }
    check();
    stateLabel.setText("");
    App.watch(this);
  }

  private void loadTitles() throws IOException {
    comboBox1.getItems().setAll("");
    comboBox1.getItems().addAll(Titles.names());
  }

  private List<Object> values() {
    return List.of(nameTextField.getText(), comboBox1.getValue() == null ? "" : comboBox1.getValue(),
        upPassTextField.getText(), hiddenCheck.isSelected(), lockCheck.isSelected(), contentPassTextField.getText());
  }

  private void check() {
    reasonLabel.setText("");
    saveButton.setDisable(!hasUnsaved());
    stateLabel.setText(hasUnsaved() ? "未保存の変更あり" : "保存済み");
  }

  @Override
  public boolean hasUnsaved() {
    return !values().equals(saved);
  }

  @FXML
  private void saveProperties() throws IOException {
    save();
  }

  @Override
  public boolean save() throws IOException {
    String name = nameTextField.getText();
    List<ProjectInfo> projects = ProjectInfoLoader.projectInfoLoader();
    if (name.isBlank()) {
      return refuse("プロジェクト名を入力してください。", nameTextField);
    }
    if (projects.stream().anyMatch(p -> p.getProjectName().equals(name)
        && !p.getProjectInfoPath().equals(project.getProjectInfoPath()))) {
      return refuse("同じ名前のプロジェクトがあります。", nameTextField);
    }
    if (lockCheck.isSelected() && contentPassTextField.getText().isEmpty()) {
      return refuse("保護するときは、パスワードを入力してください。", contentPassTextField);
    }

    FolderInfoBuilder.folderInfoBuilder(new ProjectProperty(comboBox1.getValue() == null ? "" : comboBox1.getValue(),
        upPassTextField.getText(), contentPassTextField.getText(), hiddenCheck.isSelected(), lockCheck.isSelected()),
        project.getProjectInfoPath());
    if (!name.equals(project.getProjectName())) {
      rename(name, projects);
    }
    saved = values();
    check();
    return true;
  }

  private boolean refuse(String reason, TextField field) {
    reasonLabel.setText(reason);
    field.requestFocus();
    return false;
  }

  /** ファイルの一覧はプロジェクトを名前で覚えているので、あわせて書き換える */
  private void rename(String name, List<ProjectInfo> projects) throws IOException {
    ProjectInfo renamed = new ProjectInfo(name, project.getFolderPath(), project.getProjectInfoPath());
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    items.replaceAll(item -> belongs(item) ? new ItemInfo(item.getFileName(), name, item.getFilePath()) : item);
    projects.replaceAll(p -> p.getProjectInfoPath().equals(project.getProjectInfoPath()) ? renamed : p);
    ItemInfoBuilder.itemInfoBuilder(items);
    ProjectInfoBuilder.projectInfoBuilder(projects);
    project = renamed;
    Session.setProject(renamed);
  }

  private boolean belongs(ItemInfo item) {
    return item.getFilePath().startsWith(project.getFolderPath() + "/");
  }

  @FXML
  private void addTitle() throws IOException {
    Optional<String> added = Titles.add();
    if (added.isPresent()) {
      loadTitles();
      comboBox1.setValue(added.get());
    }
  }

  @FXML
  private void deleteProject() throws IOException {
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    List<ItemInfo> removed = items.stream().filter(this::belongs).toList();
    if (!Dialogs.delete("「" + project.getProjectName() + "」を削除しますか？"
        + (removed.isEmpty() ? "" : "\n中のファイル " + removed.size() + " 個も消え、元に戻せません。"))) {
      return;
    }
    // 一覧から外してから、ファイルとフォルダを削除
    items.removeAll(removed);
    List<ProjectInfo> projects = ProjectInfoLoader.projectInfoLoader();
    projects.removeIf(p -> p.getProjectInfoPath().equals(project.getProjectInfoPath()));
    ItemInfoBuilder.itemInfoBuilder(items);
    ProjectInfoBuilder.projectInfoBuilder(projects);
    for (ItemInfo item : removed) {
      new File(GetPath.getConfigPath() + "/TextFolder/" + item.getFilePath()).delete();
    }
    new File(GetPath.getConfigPath() + "/FolderInfo/" + project.getProjectInfoPath()).delete();
    new File(GetPath.getConfigPath() + "/TextFolder/" + project.getFolderPath()).delete();
    DreamNameStore.delete(project.getFolderPath());
    FileNoteStore.delete(project.getFolderPath());
    Session.setProject(null);
    App.goWithoutCheck("top");
  }

  @FXML
  private void switchToSecondary() throws IOException {
    App.go("top");
  }
}
