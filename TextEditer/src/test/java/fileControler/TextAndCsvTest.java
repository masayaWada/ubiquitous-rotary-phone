package fileControler;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import fileControler.builder.CsvBuilder;
import fileControler.load.CsvLoader;
import fileControler.text.TextFileStore;

class TextAndCsvTest {
  @TempDir
  Path dir;

  @Test
  void 文章はカンマも空行も末尾の改行もそのまま戻る() throws Exception {
    Path file = dir.resolve("a.csv");
    for (String text : List.of("", ",", "A「1,000円, です」\n\n,\n続き", "終わり\n\n\n", "😀～①\"x\"")) {
      TextFileStore.write(file, text);
      assertEquals(text, TextFileStore.read(file));
    }
    assertEquals(1, dir.toFile().list().length, "書きかけのファイルが残っていない");
  }

  @Test
  void 古いWindowsの文字コードとBOMつきも読める() throws Exception {
    Path file = dir.resolve("a.csv");
    String text = "唯「表～①, 髙い」\n梓「はい」\n";
    Files.write(file, text.replace("\n", "\r\n").getBytes(Charset.forName("MS932")));
    assertEquals(text, TextFileStore.read(file));
    Files.write(file, ("\uFEFF" + text).getBytes(StandardCharsets.UTF_8));
    assertEquals(text, TextFileStore.read(file));
  }

  @Test
  void 一覧はカンマや引用符の入った名前も戻る() throws Exception {
    String file = dir.resolve("list.csv").toString();
    List<String[]> rows = List.of(new String[] { "a,b", "\"c\"", "" }, new String[] { "普通", "\"", "x" });
    CsvBuilder.write(file, rows);
    List<String[]> read = CsvLoader.csvLoader(file);
    assertEquals(rows.size(), read.size());
    for (int i = 0; i < rows.size(); i++) {
      assertArrayEquals(rows.get(i), read.get(i));
    }
  }

  @Test
  void 以前の版の一覧も読めて_ファイルがなければ空() throws Exception {
    Path file = dir.resolve("list.csv");
    Files.write(file, "第1話,\"仮\"題,2021/x.csv\r\n\r\n".getBytes(Charset.forName("MS932")));
    List<String[]> read = CsvLoader.csvLoader(file.toString());
    assertEquals(1, read.size());
    assertArrayEquals(new String[] { "第1話", "\"仮\"題", "2021/x.csv" }, read.get(0));
    assertTrue(CsvLoader.csvLoader(dir.resolve("none.csv").toString()).isEmpty());
  }
}
