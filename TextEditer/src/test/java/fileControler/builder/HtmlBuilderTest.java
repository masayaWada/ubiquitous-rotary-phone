package fileControler.builder;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import dataClass.CharInfo;
import dataClass.DreamName;

class HtmlBuilderTest {
  private final List<CharInfo> chars = List.of(new CharInfo("唯", "唯", "TextColor01", "#FF0000"),
      new CharInfo("唯子", "唯", "TextColor02", "#00FF00"), new CharInfo("壊", "壊", "TextColor03", "red\"><script>"));

  @Test
  void セリフの行に色を付けて_記号は文字として出す() {
    assertEquals("<p style=\"color:#FF0000\">唯「&lt;b&gt;, &amp; 」</p><p>唯は笑った</p><p>「誰？」</p><p></p><p>梓「はい」</p>",
        HtmlBuilder.lines("唯「<b>, & 」\n唯は笑った\n「誰？」\n\n梓「はい」", chars, List.of()));
  }

  @Test
  void 名前が同じキャラを優先し_いなければ頭文字で探す() {
    assertTrue(HtmlBuilder.lines("唯子「」", chars, List.of()).contains("#00FF00"));
    assertTrue(HtmlBuilder.lines("唯ちゃん「」", chars, List.of()).contains("#FF0000"));
  }

  @Test
  void 色として読めない値は使わず_スクリプトとしても壊れない() {
    assertEquals("<p>壊「」</p>", HtmlBuilder.lines("壊「」", chars, List.of()));
    assertEquals("document.body.innerHTML = \"<p>\\\\\\\"\\u2028</p>\";",
        HtmlBuilder.updateScript("\\\"\u2028", chars, List.of()));
  }

  @Test
  void 記号を仮の名前に置き換え_記号で始まるセリフに色を付ける() {
    List<DreamName> names = List.of(new DreamName("名前", "#n#", "<さくら>", "#C11574"),
        new DreamName("名字", "#n#2", "", "#1A7F45"));
    assertEquals("<p style=\"color:#C11574\"><span class=\"name\">&lt;さくら&gt;</span>「<span class=\"name\">名字</span>&amp;」</p>"
        + "<p style=\"color:#FF0000\">唯「<span class=\"name\">&lt;さくら&gt;</span>」</p>",
        HtmlBuilder.lines("#n#「#n#2&」\n唯「#n#」", chars, names));
    // 記号と同じ名前のキャラを登録してあれば、その色を使う
    assertTrue(HtmlBuilder.lines("#n#「」", List.of(new CharInfo("#n#", "#", "TextColor01", "#000001")), names)
        .contains("color:#000001"));
  }
}
