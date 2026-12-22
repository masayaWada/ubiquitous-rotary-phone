package count;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

class PageSplitterTest {
  @Test
  void 上限より短ければ分けない() {
    assertEquals(List.of(""), PageSplitter.split(""));
    assertEquals(List.of("唯「はい」\n\n"), PageSplitter.split("唯「はい」\n\n"));
    assertEquals(1, PageSplitter.split("a".repeat(2047)).size());
  }

  @Test
  void 空行_改行_文字の順に切れ目を選ぶ() {
    String a = "あ".repeat(400);
    assertEquals(List.of(a + "\n" + a, a + "\n" + a), PageSplitter.split(a + "\n" + a + "\n\n" + a + "\n" + a));
    assertEquals(List.of(a + "\n" + a, a), PageSplitter.split(a + "\n" + a + "\n" + a));
    // 題名の後の空行だけで切って、題名だけのページを作らない
    assertEquals(List.of("題\n\n" + a + "\n" + a, a), PageSplitter.split("題\n\n" + a + "\n" + a + "\n" + a));
    assertEquals(List.of("あ".repeat(1023), "あ".repeat(1023), "あ".repeat(4)), PageSplitter.split("あ".repeat(2050)));
  }

  @Test
  void どのページも上限より短く_文字は失われない() {
    StringBuilder text = new StringBuilder();
    for (int i = 0; i < 400; i++) {
      text.append("唯「").append("😀セリフ".repeat(i % 23)).append(i).append("」\n".repeat(1 + i % 3 / 2)).append(i % 7 == 0 ? "\n\n" : "");
    }
    List<String> pages = PageSplitter.split(text.toString());
    assertTrue(pages.size() > 5);
    for (String page : pages) {
      assertTrue(PageSplitter.bytes(page) < PageSplitter.LIMIT && !page.isBlank());
      assertFalse(Character.isLowSurrogate(page.charAt(0)));
    }
    assertEquals(text.toString().replace("\n", ""), String.join("", pages).replace("\n", ""));
  }
}
