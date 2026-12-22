package fileControler.transfer;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import dataClass.CharInfo;
import dataClass.DreamName;
import dataClass.FileNote;
import dataClass.ProjectProperty;
import fileControler.builder.CsvBuilder;
import fileControler.load.CsvLoader;
import fileControler.store.FileNoteStore;
import fileControler.text.TextFileStore;
import fileControler.transfer.Library.Story;
import fileControler.transfer.Library.Work;

/**
 * 作品ファイル(.temii)の読み書き。中身は zip
 * @since 1.5.0
 */
public class WorkFile {
  public static final String EXTENSION = ".temii";
  private static final String MARKER = "temii.txt";
  private static final int VERSION = 1;
  /** 壊れたファイルや、ふくらむ zip でメモリを使い切らないための上限 */
  private static final int MAX_BYTES = 50_000_000;

  /** 作品ファイルとして読めない理由。画面にそのまま出す */
  public static class UnreadableException extends IOException {
    private static final long serialVersionUID = 1L;

    UnreadableException(String reason) {
      super(reason);
    }
  }

  private WorkFile() {
  }

  /** 途中で止まっても前のファイルが壊れないよう、別名に書いてから置き換える */
  public static void write(Path file, List<Work> works) throws IOException {
    Path tmp = file.resolveSibling(file.getFileName() + ".saving");
    try {
      try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(tmp), StandardCharsets.UTF_8)) {
        put(zip, MARKER, VERSION + "\n");
        for (int i = 0; i < works.size(); i++) {
          write(zip, (i + 1) + "/", works.get(i));
        }
      }
      Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    } finally {
      Files.deleteIfExists(tmp);
    }
  }

  private static void write(ZipOutputStream zip, String folder, Work work) throws IOException {
    ProjectProperty p = work.property();
    put(zip, folder + "project.csv", CsvBuilder.toText(List.<String[]>of(new String[] { work.name(), p.getAnimeTitle(),
        p.getUploadPassword(), p.getContentPassword(), p.getHiddenFlg().toString(), p.getLockFlg().toString() })));
    put(zip, folder + "names.csv", CsvBuilder.toText(
        work.names().stream().map(n -> new String[] { n.label(), n.symbol(), n.sample(), n.color() }).toList()));
    put(zip, folder + "characters.csv", CsvBuilder
        .toText(work.characters().stream().map(c -> new String[] { c.getCharName(), c.getCharColor() }).toList()));
    List<String[]> files = new ArrayList<>();
    for (Story story : work.stories()) {
      String text = String.format("texts/%03d.txt", files.size() + 1);
      files.add(new String[] { text, story.name(), story.note().status().name(),
          FileNoteStore.escape(story.note().memo()) });
      put(zip, folder + text, story.text().replace("\n", "\r\n"));
    }
    put(zip, folder + "files.csv", CsvBuilder.toText(files));
  }

  private static void put(ZipOutputStream zip, String name, String text) throws IOException {
    zip.putNextEntry(new ZipEntry(name));
    zip.write(text.getBytes(StandardCharsets.UTF_8));
    zip.closeEntry();
  }

  /** すべて読めたときだけ返す */
  public static List<Work> read(Path file) throws IOException {
    try (ZipFile zip = new ZipFile(file.toFile(), StandardCharsets.UTF_8)) {
      if (zip.getEntry(MARKER) == null) {
        throw new UnreadableException("てみぃエディターの作品ファイルではありません。");
      }
      Reader reader = new Reader(zip);
      if (!reader.text(MARKER).strip().equals(String.valueOf(VERSION))) {
        throw new UnreadableException("新しい版で作られた作品ファイルです。てみぃエディターを新しくしてください。");
      }
      List<Work> works = new ArrayList<>();
      for (int i = 1; zip.getEntry(i + "/project.csv") != null; i++) {
        works.add(reader.work(i + "/"));
      }
      if (works.isEmpty()) {
        throw new UnreadableException("作品が入っていません。");
      }
      return works;
    } catch (ZipException | IllegalArgumentException e) {
      throw new UnreadableException("作品ファイルが壊れているか、別の種類のファイルです。");
    }
  }

  private static class Reader {
    private final ZipFile zip;
    private int left = MAX_BYTES;

    Reader(ZipFile zip) {
      this.zip = zip;
    }

    String text(String name) throws IOException {
      ZipEntry entry = zip.getEntry(name);
      if (entry == null) {
        throw new UnreadableException("作品ファイルの一部が欠けています（" + name + "）。");
      }
      try (InputStream in = zip.getInputStream(entry)) {
        byte[] bytes = in.readNBytes(left + 1);
        left -= bytes.length;
        if (left < 0) {
          throw new UnreadableException("作品ファイルが大きすぎます。");
        }
        return TextFileStore.decode(bytes);
      }
    }

    List<String[]> rows(String name, int columns) throws IOException {
      List<String[]> rows = CsvLoader.parse(text(name));
      if (rows.stream().anyMatch(row -> row.length < columns)) {
        throw new UnreadableException("作品ファイルの一部が壊れています（" + name + "）。");
      }
      return rows;
    }

    Work work(String folder) throws IOException {
      List<String[]> project = rows(folder + "project.csv", 6);
      if (project.isEmpty()) {
        throw new UnreadableException("作品ファイルの一部が壊れています（" + folder + "project.csv）。");
      }
      String[] p = project.get(0);
      List<Story> stories = new ArrayList<>();
      for (String[] row : rows(folder + "files.csv", 4)) {
        stories.add(new Story(row[1].isBlank() ? "無題" : row[1],
            new FileNote(FileNoteStore.status(row[2]), FileNoteStore.unescape(row[3])), text(folder + row[0])));
      }
      return new Work(p[0].isBlank() ? "取り込んだ作品" : p[0],
          new ProjectProperty(p[1], p[2], p[3], Boolean.valueOf(p[4]), Boolean.valueOf(p[5])),
          rows(folder + "names.csv", 4).stream().filter(row -> !row[1].isBlank())
              .map(row -> new DreamName(row[0], row[1], row[2], row[3])).toList(),
          rows(folder + "characters.csv", 2).stream().map(row -> new CharInfo(row[0], "", "", row[1])).toList(),
          stories);
    }
  }
}
