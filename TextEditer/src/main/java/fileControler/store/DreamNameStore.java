package fileControler.store;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import dataClass.DreamName;
import fileControler.builder.CsvBuilder;
import fileControler.load.CsvLoader;
import pathControler.GetPath;

/**
 * 名前変換の読み書き
 * @since 1.4.0
 */
public class DreamNameStore {
  private DreamNameStore() {
  }

  private static Path path(String projectFolder) {
    return Path.of(GetPath.getConfigPath(), "DreamName", projectFolder + ".csv");
  }

  public static List<DreamName> load(String projectFolder) throws IOException {
    List<DreamName> names = new ArrayList<>();
    for (String[] row : CsvLoader.csvLoader(path(projectFolder).toString())) {
      if (row.length >= 4 && !row[1].isBlank()) {
        names.add(new DreamName(row[0], row[1], row[2], row[3]));
      }
    }
    return names;
  }

  public static void save(String projectFolder, List<DreamName> names) throws IOException {
    CsvBuilder.write(path(projectFolder).toString(),
        names.stream().map(n -> new String[] { n.label(), n.symbol(), n.sample(), n.color() }).toList());
  }

  public static void delete(String projectFolder) throws IOException {
    Files.deleteIfExists(path(projectFolder));
  }
}
