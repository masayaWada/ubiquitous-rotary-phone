package fileControler.transfer;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dataClass.CharInfo;
import dataClass.DreamName;
import dataClass.FileNote;
import dataClass.FileNote.Status;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import dataClass.ProjectProperty;
import fileControler.create.ConfigSetup;
import fileControler.load.CharCssInfoLoader;
import fileControler.load.ItemInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.load.TitleInfoLoader;
import fileControler.transfer.Library.Story;
import fileControler.transfer.Library.Work;

class TransferTest {
  @TempDir
  Path dir;

  private final Work work = new Work("春, \"夏\"", new ProjectProperty("軽音/部", "up,1", "pw", true, true),
      List.of(new DreamName("名前", "#n#", "さくら", "#C11574")),
      List.of(new CharInfo("唯", "唯", "TextColor01", "#D92D20"), new CharInfo("梓", "梓", "TextColor02", "#1D5FD1")),
      List.of(new Story("1話", new FileNote(Status.DONE, "伏線\n\"鍵\", \\n"), "唯「#n#、😀」\n\n終わり\n"),
          new Story("1話", FileNote.EMPTY, ""), new Story("a/b:c", new FileNote(Status.POSTED, ""), "#n#")));

  @BeforeEach
  void config() throws Exception {
    System.setProperty("texteditor.config", dir.resolve("config").toString());
    ConfigSetup.prepare();
  }

  private static String describe(Work w) {
    ProjectProperty p = w.property();
    return String.join("|", w.name(), p.getAnimeTitle(), p.getUploadPassword(), p.getContentPassword(),
        "" + p.getHiddenFlg(), "" + p.getLockFlg(), w.names().toString(),
        w.characters().stream().map(c -> c.getCharName() + c.getCharColor()).toList().toString(), w.stories().toString());
  }

  @Test
  void 作品ファイルに書いて読むと元どおりになる() throws Exception {
    Path file = dir.resolve("作品.temii");
    Files.writeString(file, "前のファイル");
    WorkFile.write(file, List.of(work, work));
    List<Work> read = WorkFile.read(file);
    assertEquals(2, read.size());
    assertEquals(describe(work), describe(read.get(0)));
    try (Stream<Path> files = Files.list(dir)) {
      assertEquals(2, files.count());
    }
  }

  @Test
  void 何度取り込んでも_今ある作品とキャラの色は変わらない() throws Exception {
    ProjectInfo first = Library.add(work);
    Work changed = new Work(work.name(), work.property(), List.of(),
        List.of(new CharInfo("唯", "", "", "#000000"), new CharInfo("澪", "", "", "#111111")),
        List.of(new Story("別", FileNote.EMPTY, "別の話")));
    ProjectInfo second = Library.add(changed);
    ProjectInfo third = Library.add(work);

    assertEquals(List.of(work.name(), work.name() + " (2)", work.name() + " (3)"),
        ProjectInfoLoader.projectInfoLoader().stream().map(ProjectInfo::getProjectName).toList());
    assertEquals(3, Stream.of(first, second, third).map(ProjectInfo::getFolderPath).distinct().count());
    Work read = Library.read(first);
    assertEquals(List.of("1話", "1話 (2)", "a/b:c"), read.stories().stream().map(Story::name).toList());
    assertEquals(work.stories().get(0), read.stories().get(0));
    assertEquals(work.names(), read.names());
    assertTrue(read.property().getLockFlg());
    // タイトルはファイル名に使える形になり、キャラは 1 つのタイトルにまとまる
    assertEquals(1, TitleInfoLoader.titleInfoLoader().size());
    assertEquals(List.of("唯#D92D20 TextColor01", "梓#1D5FD1 TextColor02", "澪#111111 TextColor03"),
        CharCssInfoLoader.charCssInfoLoader("軽音_部").stream()
            .map(c -> c.getCharName() + c.getCharColor() + " " + c.getCssClassName()).toList());
  }

  @Test
  void 読めないファイルは_理由を伝えて何も足さない() throws Exception {
    Path file = dir.resolve("x.temii");
    Files.writeString(file, "ただの文章");
    assertThrows(WorkFile.UnreadableException.class, () -> WorkFile.read(file));
    zip(file, "a.txt", "");
    assertThrows(WorkFile.UnreadableException.class, () -> WorkFile.read(file));
    zip(file, "temii.txt", "2");
    assertTrue(assertThrows(WorkFile.UnreadableException.class, () -> WorkFile.read(file)).getMessage().contains("新しい版"));
    zip(file, "temii.txt", "1", "1/project.csv", "A,,,,false,false", "1/names.csv", "", "1/characters.csv", "",
        "1/files.csv", "../../x.txt,1話,DRAFT,");
    assertTrue(assertThrows(WorkFile.UnreadableException.class, () -> WorkFile.read(file)).getMessage().contains("欠けて"));
    WorkFile.write(file, List.of(work));
    byte[] whole = Files.readAllBytes(file);
    Files.write(file, java.util.Arrays.copyOf(whole, whole.length / 2));
    assertThrows(WorkFile.UnreadableException.class, () -> WorkFile.read(file));
    assertTrue(ProjectInfoLoader.projectInfoLoader().isEmpty());
  }

  @Test
  void テキストは番号順に書き出し_今あるフォルダには混ぜない() throws Exception {
    Path symbols = TextFiles.write(dir, work, false);
    Path samples = TextFiles.write(dir, work, true);
    assertEquals("春, _夏_", symbols.getFileName().toString());
    assertEquals("春, _夏_ (2)", samples.getFileName().toString());
    try (Stream<Path> files = Files.list(symbols)) {
      assertEquals(List.of("01_1話.txt", "02_1話.txt", "03_a_b_c.txt"),
          files.map(f -> f.getFileName().toString()).sorted().toList());
    }
    assertEquals("唯「#n#、😀」\r\n\r\n終わり\r\n", Files.readString(symbols.resolve("01_1話.txt")));
    assertEquals("さくら", Files.readString(samples.resolve("03_a_b_c.txt")));
  }

  @Test
  void 文字コードの違うテキストを_話として足せる() throws Exception {
    ProjectInfo project = Library.add(work);
    for (Charset charset : List.of(StandardCharsets.UTF_8, StandardCharsets.UTF_16, Charset.forName("MS932"))) {
      Path file = dir.resolve("1話.TXT");
      Files.write(file, "唯「はい」\r\n".getBytes(charset));
      assertEquals("唯「はい」\n", TextFiles.read(file).text(), charset.name());
    }
    Path file = dir.resolve("memo.txt");
    Files.write(file, "\uFEFF唯".getBytes(StandardCharsets.UTF_16LE));
    assertEquals("唯", TextFiles.read(file).text());

    List<ItemInfo> added = Library.addStories(project, List.of(TextFiles.read(dir.resolve("1話.TXT")), TextFiles.read(file)));
    assertEquals(List.of("1話 (3)", "memo"), added.stream().map(ItemInfo::getFileName).toList());
    assertEquals(5, ItemInfoLoader.itemInfoLoader().size());
    assertEquals(Status.DONE, Library.read(project).stories().get(0).note().status());
  }

  @Test
  void ファイル名に使えない名前を直す() {
    assertEquals("無題", SafeNames.forFile(" .. "));
    assertEquals("_con.txt", SafeNames.forFile("con.txt"));
    assertEquals("a_b", SafeNames.forFile("a?b. "));
    assertEquals(79, SafeNames.forFile("あ".repeat(79) + "😀").length());
  }

  private static void zip(Path file, String... entries) throws Exception {
    try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
      for (int i = 0; i < entries.length; i += 2) {
        zip.putNextEntry(new ZipEntry(entries[i]));
        zip.write(entries[i + 1].getBytes(StandardCharsets.UTF_8));
      }
    }
  }
}
