package fileControler.builder;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import dataClass.CharInfo;

class HtmlBuilderTest {
  private final List<CharInfo> chars = List.of(new CharInfo("唯", "唯", "TextColor01", "#FF0000"),
      new CharInfo("唯子", "唯", "TextColor02", "#00FF00"), new CharInfo("壊", "壊", "TextColor03", "red\"><script>"));

  @Test
  void セリフの行に色を付けて_記号は文字として出す() {
    assertEquals("<p style=\"color:#FF0000\">唯「&lt;b&gt;, &amp; 」</p><p>唯は笑った</p><p>「誰？」</p><p></p><p>梓「はい」</p>",
        HtmlBuilder.lines("唯「<b>, & 」\n唯は笑った\n「誰？」\n\n梓「はい」", chars));
  }

  @Test
  void 名前が同じキャラを優先し_いなければ頭文字で探す() {
    assertTrue(HtmlBuilder.lines("唯子「」", chars).contains("#00FF00"));
    assertTrue(HtmlBuilder.lines("唯ちゃん「」", chars).contains("#FF0000"));
  }

  @Test
  void 色として読めない値は使わず_スクリプトとしても壊れない() {
    assertEquals("<p>壊「」</p>", HtmlBuilder.lines("壊「」", chars));
    assertEquals("document.body.innerHTML = \"<p>\\\\\\\"\\u2028</p>\";",
        HtmlBuilder.updateScript("\\\"\u2028", chars));
  }
}
