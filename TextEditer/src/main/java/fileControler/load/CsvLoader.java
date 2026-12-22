package fileControler.load;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import fileControler.text.TextFileStore;

/**
 * 一覧(CSV)の読み込み。文章には使わない
 * @since 1.0.0
 */
public class CsvLoader {
  private CsvLoader() {
  }

  /** ファイルがなければ空のリストを返す */
  public static List<String[]> csvLoader(String filePath) throws IOException {
    Path path = Path.of(filePath);
    return Files.exists(path) ? parse(TextFileStore.read(path)) : new ArrayList<>();
  }

  public static List<String[]> parse(String text) {
    List<String[]> data = new ArrayList<>();
    for (String line : text.split("\n")) {
      if (!line.isBlank()) {
        data.add(parseLine(line));
      }
    }
    return data;
  }

  static String[] parseLine(String line) {
    List<String> fields = new ArrayList<>();
    int pos = 0;
    while (pos <= line.length()) {
      int end = quotedEnd(line, pos);
      if (end > 0) {
        fields.add(line.substring(pos + 1, end).replace("\"\"", "\""));
        pos = end + 2;
      } else {
        int comma = line.indexOf(',', pos);
        if (comma < 0) {
          comma = line.length();
        }
        fields.add(line.substring(pos, comma));
        pos = comma + 1;
      }
    }
    return fields.toArray(new String[0]);
  }

  /** 引用符で正しく囲まれた項目なら閉じる位置を返す。違えば -1(1.0.1 は引用符をそのまま保存していた) */
  private static int quotedEnd(String line, int start) {
    if (start >= line.length() || line.charAt(start) != '"') {
      return -1;
    }
    for (int i = start + 1; i < line.length(); i++) {
      if (line.charAt(i) != '"') {
        continue;
      }
      if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
        i++;
      } else {
        return i + 1 == line.length() || line.charAt(i + 1) == ',' ? i : -1;
      }
    }
    return -1;
  }
}
