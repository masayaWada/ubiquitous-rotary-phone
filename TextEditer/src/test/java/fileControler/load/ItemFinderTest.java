package fileControler.load;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import dataClass.CharInfo;
import dataClass.ItemInfo;

class ItemFinderTest {
  @Test
  void 同じ名前のファイルを行で区別する() {
    List<ItemInfo> items = List.of(new ItemInfo("1話", "A", "a/1"), new ItemInfo("1話", "B", "b/1"),
        new ItemInfo("1話", "A", "a/2"));
    assertEquals(0, ItemFinder.indexOfRow(items, "A", 1));
    assertEquals(2, ItemFinder.indexOfRow(items, "A", 2));
    assertEquals(-1, ItemFinder.indexOfRow(items, "A", 3));
  }

  @Test
  void キャラの色の番号は11人目以降も重ならず_空いた番号を使う() {
    List<CharInfo> chars = new ArrayList<>();
    for (int i = 1; i <= 12; i++) {
      String name = ItemFinder.unusedCssClassName(chars);
      assertEquals(String.format("TextColor%02d", i), name);
      chars.add(new CharInfo("c", "c", name, "#000000"));
    }
    chars.remove(4);
    assertEquals("TextColor05", ItemFinder.unusedCssClassName(chars));
  }
}
