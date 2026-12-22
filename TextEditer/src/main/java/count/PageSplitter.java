package count;

import java.util.ArrayList;
import java.util.List;

/**
 * 投稿できる長さのページに分ける
 * @since 1.4.0
 */
public class PageSplitter {
  /** この Byte 数に達しないように分ける(画面の表示が赤になるのと同じ数) */
  public static final int LIMIT = 2048;

  private PageSplitter() {
  }

  public static int bytes(String text) {
    return ByteCounter.getByte(text, "Shift_JIS");
  }

  /** できるだけ長く入れ、空行・改行・文字の順に切れ目を探す。切れ目の空行は、前後どちらのページにも入れない */
  public static List<String> split(String text) {
    List<String> pages = new ArrayList<>();
    String rest = text;
    while (bytes(rest) >= LIMIT) {
      int max = longest(rest);
      // 次の文字が改行なら、ちょうどそこで切れる
      String head = rest.substring(0, Math.min(max + 1, rest.length()));
      int cut = head.lastIndexOf("\n\n");
      // 空行がページの前半にしかなければ、短くなりすぎるので改行で切る
      if (cut < max / 2 || rest.substring(0, cut).isBlank()) {
        cut = head.lastIndexOf('\n');
      }
      if (cut <= 0 || rest.substring(0, cut).isBlank()) {
        cut = max;
      }
      pages.add(trimEnd(rest.substring(0, cut)));
      rest = trimStart(rest.substring(cut));
    }
    if (!rest.isBlank() || pages.isEmpty()) {
      pages.add(rest);
    }
    return pages;
  }

  /** 上限に達しない最大の文字数。絵文字などの 2 つ組の途中では切らない */
  private static int longest(String text) {
    int size = 0;
    int i = 0;
    while (i < text.length()) {
      int next = text.offsetByCodePoints(i, 1);
      size += bytes(text.substring(i, next));
      if (size >= LIMIT) {
        break;
      }
      i = next;
    }
    return i;
  }

  private static String trimEnd(String page) {
    return page.replaceFirst("\\n+$", "");
  }

  private static String trimStart(String page) {
    return page.replaceFirst("^\\n+", "");
  }
}
