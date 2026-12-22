package fileControler.store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dataClass.FileNote;
import dataClass.FileNote.Status;
import fileControler.builder.CsvBuilder;
import fileControler.load.CsvLoader;
import pathControler.GetPath;

/**
 * 話ごとの状態とメモの読み書き。ファイルのパスで引く
 * @since 1.4.0
 */
public class FileNoteStore {
  private FileNoteStore() {
  }

  private static Path path(String projectFolder) {
    return Path.of(GetPath.getConfigPath(), "FileNote", projectFolder + ".csv");
  }

  public static Map<String, FileNote> load(String projectFolder) throws IOException {
    Map<String, FileNote> notes = new LinkedHashMap<>();
    for (String[] row : CsvLoader.csvLoader(path(projectFolder).toString())) {
      if (row.length >= 3) {
        notes.put(row[0], new FileNote(status(row[1]), unescape(row[2])));
      }
    }
    return notes;
  }

  public static void save(String projectFolder, Map<String, FileNote> notes) throws IOException {
    List<String[]> rows = notes.entrySet().stream().filter(e -> !e.getValue().equals(FileNote.EMPTY))
        .map(e -> new String[] { e.getKey(), e.getValue().status().name(), escape(e.getValue().memo()) }).toList();
    CsvBuilder.write(path(projectFolder).toString(), rows);
  }

  public static void delete(String projectFolder) throws IOException {
    Files.deleteIfExists(path(projectFolder));
  }

  private static Status status(String name) {
    for (Status status : Status.values()) {
      if (status.name().equals(name)) {
        return status;
      }
    }
    return Status.DRAFT;
  }

  /** 1 件を 1 行で保存するので、メモの改行は \n と書く */
  private static String escape(String memo) {
    return memo.replace("\\", "\\\\").replace("\n", "\\n");
  }

  private static String unescape(String saved) {
    StringBuilder memo = new StringBuilder();
    for (int i = 0; i < saved.length(); i++) {
      char c = saved.charAt(i);
      if (c == '\\' && i + 1 < saved.length()) {
        char next = saved.charAt(++i);
        memo.append(next == 'n' ? '\n' : next);
      } else {
        memo.append(c);
      }
    }
    return memo.toString();
  }
}
