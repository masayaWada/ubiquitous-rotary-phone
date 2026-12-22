package JavaFXSample.javafx;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import JavaFXSample.javafx.Dialogs.Choice;
import converter.CharConverter;
import dataClass.FileNote;
import dataClass.FileNote.Status;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import dataClass.ProjectProperty;
import date.GetDate;
import fileControler.builder.FolderInfoBuilder;
import fileControler.builder.ItemInfoBuilder;
import fileControler.builder.ProjectInfoBuilder;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.store.FileNoteStore;
import fileControler.text.TextFileStore;
import fileControler.transfer.Library;
import fileControler.transfer.Library.Story;
import fileControler.transfer.Library.Work;
import fileControler.transfer.SafeNames;
import fileControler.transfer.TextFiles;
import fileControler.transfer.WorkFile;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.BooleanBinding;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextArea;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import pathControler.GetPath;

/**
 * Top画面のコントローラー。プロジェクトを選び、中のファイルを操作する
 * @since 1.0.0
 * @author wadamasaya
 */
public class TopController {
  @FXML
  private ComboBox<ProjectInfo> projectNameComboBox;
  @FXML
  private ListView<ItemInfo> fileList;
  @FXML
  private Label emptyLabel;
  @FXML
  private Button projectInfoButton;
  @FXML
  private Button createFileButton;
  @FXML
  private Button editFileButton;
  @FXML
  private Button editFileNameButton;
  @FXML
  private Button deleteButton;
  @FXML
  private Button dreamNameButton;
  @FXML
  private Button exportButton;
  @FXML
  private VBox notePane;
  @FXML
  private Button moveUpButton;
  @FXML
  private Button moveDownButton;
  @FXML
  private ComboBox<Status> statusComboBox;
  @FXML
  private TextArea memoArea;

  /** 一覧で名前を隠すプロジェクト */
  private final Set<String> hidden = new HashSet<>();
  private Map<String, FileNote> notes = new HashMap<>();
  /** 選んだ話の状態とメモを欄に出している間は、保存しない */
  private boolean showingNote;

  public void initialize() throws IOException {
    projectNameComboBox.setConverter(new StringConverter<>() {
      @Override
      public String toString(ProjectInfo project) {
        if (project == null) {
          return "";
        }
        String name = project.getProjectName();
        return hidden.contains(project.getProjectInfoPath()) ? CharConverter.stringMask(name) : name;
      }

      @Override
      public ProjectInfo fromString(String text) {
        return null;
      }
    });
    IconCell.use(fileList, ItemInfo::getFileName, this::fileMark, editFileButton::fire);

    fileList.addEventFilter(KeyEvent.KEY_PRESSED, this::listKey);

    BooleanBinding noProject = projectNameComboBox.valueProperty().isNull();
    projectInfoButton.disableProperty().bind(noProject);
    createFileButton.disableProperty().bind(noProject);
    dreamNameButton.disableProperty().bind(noProject);
    exportButton.disableProperty().bind(Bindings.isEmpty(projectNameComboBox.getItems()));
    BooleanBinding noFile = fileList.getSelectionModel().selectedItemProperty().isNull();
    editFileButton.disableProperty().bind(noFile);
    editFileNameButton.disableProperty().bind(noFile);
    deleteButton.disableProperty().bind(noFile);
    notePane.disableProperty().bind(noFile);
    statusComboBox.getItems().setAll(Status.values());
    fileList.getSelectionModel().selectedItemProperty().addListener((o, before, after) -> showNote(after));
    statusComboBox.valueProperty().addListener((o, before, after) -> saveNote());
    memoArea.textProperty().addListener((o, before, after) -> saveNote());

    loadProjects();
    if (Session.getProject() != null) {
      select(Session.getProject());
    }
    showFiles();
    projectNameComboBox.valueProperty().addListener((o, before, after) -> {
      if (after != null && !isOpened(after)) {
        // ダイアログを出すことがあるので、選ぶ処理が終わってから開く
        Platform.runLater(() -> openProject(after));
      }
    });
  }

  private void loadProjects() throws IOException {
    List<ProjectInfo> projects = ProjectInfoLoader.projectInfoLoader();
    hidden.clear();
    for (ProjectInfo project : projects) {
      if (FolderInfoLoader.folderInfoLoader(project.getProjectInfoPath()).getHiddenFlg()) {
        hidden.add(project.getProjectInfoPath());
      }
    }
    projectNameComboBox.getItems().setAll(projects);
  }

  private void select(ProjectInfo project) {
    projectNameComboBox.getItems().stream()
        .filter(p -> p.getProjectInfoPath().equals(project.getProjectInfoPath())).findFirst()
        .ifPresent(projectNameComboBox::setValue);
  }

  private static boolean isOpened(ProjectInfo project) {
    return Session.getProject() != null
        && Session.getProject().getProjectInfoPath().equals(project.getProjectInfoPath());
  }

  private void openProject(ProjectInfo project) {
    try {
      ProjectProperty property = FolderInfoLoader.folderInfoLoader(project.getProjectInfoPath());
      if (property.getLockFlg()) {
        String shown = projectNameComboBox.getConverter().toString(project);
        Optional<String> password = Dialogs.password(shown);
        boolean correct = password.isPresent() && password.get().equals(property.getContentPassword());
        if (!correct) {
          if (password.isPresent()) {
            Dialogs.info("パスワードが違います。");
          }
          // 前に開いていたプロジェクトに戻す
          projectNameComboBox.setValue(null);
          if (Session.getProject() != null) {
            select(Session.getProject());
          }
          return;
        }
      }
      Session.setProject(project);
      showFiles();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  /** 一覧の行の先頭に付ける、アイコンと状態の印 */
  private Node fileMark(ItemInfo item) {
    Status status = notes.getOrDefault(item.getFilePath(), FileNote.EMPTY).status();
    Label label = new Label(status.toString());
    label.getStyleClass().addAll("status", "status-" + status.name().toLowerCase());
    HBox mark = new HBox(10, new LucideIcon("file-text"), label);
    mark.setAlignment(Pos.CENTER_LEFT);
    return mark;
  }

  private void showNote(ItemInfo item) {
    FileNote note = item == null ? FileNote.EMPTY : notes.getOrDefault(item.getFilePath(), FileNote.EMPTY);
    showingNote = true;
    statusComboBox.setValue(note.status());
    memoArea.setText(note.memo());
    showingNote = false;
    int index = fileList.getSelectionModel().getSelectedIndex();
    moveUpButton.setDisable(index <= 0);
    moveDownButton.setDisable(index < 0 || index == fileList.getItems().size() - 1);
  }

  /** 状態とメモは、変えるたびに保存する */
  private void saveNote() {
    ItemInfo item = fileList.getSelectionModel().getSelectedItem();
    if (showingNote || item == null) {
      return;
    }
    FileNote before = notes.put(item.getFilePath(), new FileNote(statusComboBox.getValue(), memoArea.getText()));
    try {
      FileNoteStore.save(Session.getProject().getFolderPath(), notes);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    if ((before == null ? Status.DRAFT : before.status()) != statusComboBox.getValue()) {
      fileList.refresh();
    }
  }

  @FXML
  private void moveUp() throws IOException {
    move(-1);
  }

  @FXML
  private void moveDown() throws IOException {
    move(1);
  }

  /** 一覧の順番はファイルの行の順番なので、隣の話と行を入れ替える */
  private void move(int step) throws IOException {
    int index = fileList.getSelectionModel().getSelectedIndex();
    ItemInfo target = fileList.getItems().get(index);
    ItemInfo neighbor = fileList.getItems().get(index + step);
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    items.replaceAll(item -> item.getFilePath().equals(target.getFilePath()) ? neighbor
        : item.getFilePath().equals(neighbor.getFilePath()) ? target : item);
    ItemInfoBuilder.itemInfoBuilder(items);
    Session.setFile(target);
    showFiles();
  }

  private void showFiles() throws IOException {
    // すぐに矢印や Enter で一覧を操作できるようにする
    Platform.runLater(fileList::requestFocus);
    ProjectInfo project = Session.getProject();
    if (project == null) {
      fileList.getItems().clear();
      emptyLabel.setText(projectNameComboBox.getItems().isEmpty()
          ? "「新規プロジェクト」で、最初の作品を作りましょう。" : "上の欄からプロジェクトを選んでください。");
      return;
    }
    emptyLabel.setText("まだファイルがありません。「新規ファイル」で書き始められます。");
    notes = FileNoteStore.load(project.getFolderPath());
    fileList.getItems().setAll(ItemInfoLoader.itemInfoLoader().stream()
        .filter(item -> item.getParentFolderPath().equals(project.getProjectName())).toList());
    // 直前まで編集していたファイル(なければ先頭)を選んでおく
    fileList.getSelectionModel().selectFirst();
    for (ItemInfo item : fileList.getItems()) {
      if (Session.getFile() != null && item.getFilePath().equals(Session.getFile().getFilePath())) {
        fileList.getSelectionModel().select(item);
      }
    }
  }

  @FXML
  private void createProject() throws IOException {
    List<ProjectInfo> projects = ProjectInfoLoader.projectInfoLoader();
    Optional<String> name = Dialogs.name("新しいプロジェクトの名前を入力してください。", "folder-plus", "",
        value -> projects.stream().anyMatch(p -> p.getProjectName().equals(value)) ? "同じ名前のプロジェクトがあります。" : null);
    if (name.isEmpty()) {
      return;
    }
    String id = GetDate.getNowDate();
    ProjectInfo project = new ProjectInfo(name.get(), id, id + ".properties");
    Files.createDirectories(Path.of(GetPath.getConfigPath(), "TextFolder", id));
    FolderInfoBuilder.folderInfoBuilder(new ProjectProperty("", "", "", false, false), project.getProjectInfoPath());
    projects.add(project);
    ProjectInfoBuilder.projectInfoBuilder(projects);

    // 作ったらそのまま使えるように、開いておく
    Session.setProject(project);
    loadProjects();
    select(project);
    showFiles();
  }

  @FXML
  private void createFile() throws IOException {
    ProjectInfo project = Session.getProject();
    Optional<String> name = Dialogs.name("新しいファイルの名前を入力してください。", "file-plus", "", value -> usedFileName(value, null));
    if (name.isEmpty()) {
      return;
    }
    ItemInfo item = new ItemInfo(name.get(), project.getProjectName(),
        project.getFolderPath() + "/" + GetDate.getNowDate() + ".csv");
    Path file = Path.of(GetPath.getConfigPath(), "TextFolder", item.getFilePath());
    Files.createDirectories(file.getParent());
    TextFileStore.write(file, "");
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    items.add(item);
    ItemInfoBuilder.itemInfoBuilder(items);

    // すぐに書き始められるように、編集画面を開く
    Session.setFile(item);
    App.go("editFile");
  }

  private String usedFileName(String name, ItemInfo except) {
    return fileList.getItems().stream().anyMatch(item -> item != except && item.getFileName().equals(name))
        ? "同じ名前のファイルがあります。" : null;
  }

  @FXML
  private void fileEdit() throws IOException {
    Session.setFile(fileList.getSelectionModel().getSelectedItem());
    App.go("editFile");
  }

  @FXML
  private void fileNameEdit() throws IOException {
    ItemInfo target = fileList.getSelectionModel().getSelectedItem();
    Optional<String> name = Dialogs.name("新しい名前を入力してください。", "text-cursor-input", target.getFileName(),
        value -> usedFileName(value, target));
    if (name.isEmpty()) {
      return;
    }
    ItemInfo renamed = new ItemInfo(name.get(), target.getParentFolderPath(), target.getFilePath());
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    items.replaceAll(item -> item.getFilePath().equals(target.getFilePath()) ? renamed : item);
    ItemInfoBuilder.itemInfoBuilder(items);
    Session.setFile(renamed);
    showFiles();
  }

  @FXML
  private void deleteContent() throws IOException {
    ItemInfo target = fileList.getSelectionModel().getSelectedItem();
    if (!Dialogs.delete("「" + target.getFileName() + "」を削除しますか？\n書いた文章は元に戻せません。")) {
      return;
    }
    // 一覧から外してから、ファイルを削除
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    items.removeIf(item -> item.getFilePath().equals(target.getFilePath()));
    ItemInfoBuilder.itemInfoBuilder(items);
    Files.deleteIfExists(Path.of(GetPath.getConfigPath(), "TextFolder", target.getFilePath()));
    notes.remove(target.getFilePath());
    FileNoteStore.save(Session.getProject().getFolderPath(), notes);
    showFiles();
  }

  private void listKey(KeyEvent event) {
    if (event.getCode() == KeyCode.ENTER) {
      editFileButton.fire();
      event.consume();
    }
  }

  @FXML
  private void exportWorks() throws IOException {
    ProjectInfo project = Session.getProject();
    boolean opened = project != null;
    boolean hasStory = !fileList.getItems().isEmpty();
    String choice = Dialogs.choose("何を書き出しますか？", "upload",
        "作品ファイルは暗号化されません。パスワードも入るので、人に渡すときは気をつけてください。",
        List.of(new Choice("work", "このプロジェクト（作品ファイル）", "話・順番・メモ・名前変換・キャラの色を 1 つにまとめます", opened),
            new Choice("all", "すべてのプロジェクト（作品ファイル）", "バックアップや、別のパソコンへの引っ越しに", true),
            new Choice("text", "テキスト（記号のまま）", "1 話ごとの txt。名前変換の記号はそのまま残します", hasStory),
            new Choice("sample", "テキスト（仮の名前）", "1 話ごとの txt。記号を仮の名前に置き換えます", hasStory)))
        .orElse("");
    if (choice.equals("work") || choice.equals("all")) {
      List<Work> works = new ArrayList<>();
      for (ProjectInfo p : choice.equals("work") ? List.of(project) : ProjectInfoLoader.projectInfoLoader()) {
        works.add(Library.read(p));
      }
      Path file = FilePicker.current.saveWorkFile(choice.equals("work") ? SafeNames.forFile(project.getProjectName())
          : "てみぃエディター_" + LocalDate.now());
      if (file != null) {
        WorkFile.write(file, works);
        Dialogs.info("プロジェクト " + works.size() + " 件を書き出しました。\n" + file);
      }
    } else if (!choice.isEmpty()) {
      Path parent = FilePicker.current.folder();
      if (parent != null) {
        Path folder = TextFiles.write(parent, Library.read(project), choice.equals("sample"));
        Dialogs.info(fileList.getItems().size() + " 話を書き出しました。\n" + folder);
      }
    }
  }

  /** 作品ファイルは新しい作品として、テキストは開いている作品の話として足す */
  @FXML
  private void importFiles() throws IOException {
    List<Work> works = new ArrayList<>();
    List<Story> stories = new ArrayList<>();
    try {
      // すべて読めることを確かめてから足す
      for (Path file : FilePicker.current.open()) {
        String name = file.getFileName().toString().toLowerCase();
        if (name.endsWith(".txt")) {
          stories.add(TextFiles.read(file));
        } else {
          works.addAll(WorkFile.read(file));
        }
      }
    } catch (WorkFile.UnreadableException e) {
      Dialogs.info("取り込めませんでした。\n" + e.getMessage());
      return;
    }
    if (!stories.isEmpty() && Session.getProject() == null) {
      Dialogs.info("テキストを取り込むプロジェクトを、先に選んでください。");
      return;
    }
    if (works.isEmpty() && stories.isEmpty()) {
      return;
    }
    if (!stories.isEmpty()) {
      Session.setFile(Library.addStories(Session.getProject(), stories).get(0));
    }
    for (Work work : works) {
      ProjectInfo added = Library.add(work);
      if (!work.property().getLockFlg()) {
        Session.setProject(added);
      }
    }
    loadProjects();
    if (Session.getProject() != null) {
      select(Session.getProject());
    }
    showFiles();
    Dialogs.info((works.isEmpty() ? "" : "プロジェクト " + works.size() + " 件")
        + (works.isEmpty() || stories.isEmpty() ? "" : "と、") + (stories.isEmpty() ? "" : "テキスト " + stories.size() + " 話")
        + "を取り込みました。");
  }

  @FXML
  private void switchToEditInfo() throws IOException {
    App.go("editInfo");
  }

  @FXML
  private void switchToDreamName() throws IOException {
    DreamNameController.open("top");
  }

  @FXML
  private void switchToEditTitle() throws IOException {
    App.go("editTitle");
  }

  @FXML
  private void switchToEditCharacter() throws IOException {
    App.go("editCharacter");
  }
}
