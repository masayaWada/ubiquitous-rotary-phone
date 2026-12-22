package fileControler.transfer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dataClass.CharInfo;
import dataClass.DreamName;
import dataClass.FileNote;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import dataClass.ProjectProperty;
import dataClass.TitleInfo;
import date.GetDate;
import fileControler.builder.CharCssInfoBuilder;
import fileControler.builder.FolderInfoBuilder;
import fileControler.builder.ItemInfoBuilder;
import fileControler.builder.ProjectInfoBuilder;
import fileControler.builder.TitleInfoBuilder;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.load.TitleInfoLoader;
import fileControler.store.DreamNameStore;
import fileControler.store.FileNoteStore;
import fileControler.text.TextFileStore;
import pathControler.GetPath;

/**
 * 保存してあるデータと、書き出し・取り込みの間をつなぐ
 * @since 1.5.0
 */
public class Library {
  /** 1 話 */
  public record Story(String name, FileNote note, String text) {
  }

  /** 1 作品の中身すべて */
  public record Work(String name, ProjectProperty property, List<DreamName> names, List<CharInfo> characters,
      List<Story> stories) {
  }

  private Library() {
  }

  private static Path texts() {
    return Path.of(GetPath.getConfigPath(), "TextFolder");
  }

  public static Work read(ProjectInfo project) throws IOException {
    ProjectProperty property = FolderInfoLoader.folderInfoLoader(project.getProjectInfoPath());
    Map<String, FileNote> notes = FileNoteStore.load(project.getFolderPath());
    List<Story> stories = new ArrayList<>();
    for (ItemInfo item : ItemInfoLoader.itemInfoLoader()) {
      if (item.getParentFolderPath().equals(project.getProjectName())) {
        stories.add(new Story(item.getFileName(), notes.getOrDefault(item.getFilePath(), FileNote.EMPTY),
            TextFileStore.read(texts().resolve(item.getFilePath()))));
      }
    }
    return new Work(project.getProjectName(), property, DreamNameStore.load(project.getFolderPath()),
        CharCssInfoLoader.charCssInfoLoader(property.getAnimeTitle()), stories);
  }

  /** 新しい作品として足す。一覧への登録は最後なので、途中で失敗しても今ある作品には影響しない */
  public static ProjectInfo add(Work work) throws IOException {
    List<ProjectInfo> projects = ProjectInfoLoader.projectInfoLoader();
    String name = SafeNames.unused(work.name(), n -> projects.stream().anyMatch(p -> p.getProjectName().equals(n)));
    String folder = newFolder();
    ProjectInfo project = new ProjectInfo(name, folder, folder + ".properties");
    ProjectProperty old = work.property();
    String title = addTitle(old.getAnimeTitle(), work.characters());
    FolderInfoBuilder.folderInfoBuilder(new ProjectProperty(title, old.getUploadPassword(), old.getContentPassword(),
        old.getHiddenFlg(), old.getLockFlg()), project.getProjectInfoPath());
    DreamNameStore.save(folder, work.names());
    addStories(project, work.stories());
    projects.add(project);
    ProjectInfoBuilder.projectInfoBuilder(projects);
    return project;
  }

  /** 作品の最後に話を足す */
  public static List<ItemInfo> addStories(ProjectInfo project, List<Story> stories) throws IOException {
    List<ItemInfo> items = ItemInfoLoader.itemInfoLoader();
    Map<String, FileNote> notes = new LinkedHashMap<>(FileNoteStore.load(project.getFolderPath()));
    List<ItemInfo> added = new ArrayList<>();
    Path folder = Files.createDirectories(texts().resolve(project.getFolderPath()));
    int number = 0;
    for (Story story : stories) {
      String file;
      do {
        number++;
        file = GetDate.getNowDate() + "-" + number + ".csv";
      } while (Files.exists(folder.resolve(file)));
      TextFileStore.write(folder.resolve(file), story.text());
      String name = SafeNames.unused(story.name(), n -> items.stream()
          .anyMatch(i -> i.getParentFolderPath().equals(project.getProjectName()) && i.getFileName().equals(n)));
      ItemInfo item = new ItemInfo(name, project.getProjectName(), project.getFolderPath() + "/" + file);
      items.add(item);
      added.add(item);
      notes.put(item.getFilePath(), story.note());
    }
    FileNoteStore.save(project.getFolderPath(), notes);
    ItemInfoBuilder.itemInfoBuilder(items);
    return added;
  }

  private static String newFolder() throws IOException {
    String base = GetDate.getNowDate();
    String folder = base;
    for (int i = 2; Files.exists(texts().resolve(folder)); i++) {
      folder = base + "-" + i;
    }
    Files.createDirectories(texts().resolve(folder));
    return folder;
  }

  /** タイトルとキャラを足す。同じタイトルがあれば、いないキャラだけを足して、今ある色は変えない */
  private static String addTitle(String title, List<CharInfo> characters) throws IOException {
    if (title.isBlank()) {
      return "";
    }
    // タイトルはそのままファイル名になる
    String safe = SafeNames.forFile(title);
    List<TitleInfo> titles = TitleInfoLoader.titleInfoLoader();
    String name = titles.stream().map(TitleInfo::getTitle).filter(safe::equalsIgnoreCase).findFirst().orElse(null);
    boolean exists = name != null;
    if (!exists) {
      name = safe;
    }
    List<CharInfo> all = new ArrayList<>(exists ? CharCssInfoLoader.charCssInfoLoader(name) : List.of());
    for (CharInfo c : characters) {
      if (!c.getCharName().isBlank() && all.stream().noneMatch(a -> a.getCharName().equals(c.getCharName()))) {
        all.add(new CharInfo(c.getCharName(), c.getCharName().substring(0, 1),
            CharCssInfoBuilder.unusedCssClassName(all), c.getCharColor()));
      }
    }
    CharCssInfoBuilder.charCssInfoBuilder(all, name);
    if (!exists) {
      titles.add(new TitleInfo(name, name + ".csv"));
      TitleInfoBuilder.itemInfoBuilder(titles);
    }
    return name;
  }
}
