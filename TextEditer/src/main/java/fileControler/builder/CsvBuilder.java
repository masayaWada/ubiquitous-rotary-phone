package fileControler.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import fileControler.text.TextFileStore;

/**
 * 一覧(CSV)の書き込み
 * @since 1.1.0
 */
public class CsvBuilder {
  private CsvBuilder() {
  }

  public static void write(String filePath, List<String[]> rows) throws IOException {
    StringBuilder sb = new StringBuilder();
    for (String[] row : rows) {
      for (int i = 0; i < row.length; i++) {
        sb.append(i == 0 ? "" : ",").append(quote(row[i]));
      }
      sb.append('\n');
    }
    TextFileStore.write(Path.of(filePath), sb.toString());
  }

  private static String quote(String value) {
    if (value.contains(",") || value.contains("\"")) {
      return "\"" + value.replace("\"", "\"\"") + "\"";
    }
    return value;
  }
}
