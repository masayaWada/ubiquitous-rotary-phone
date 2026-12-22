package fileControler.builder;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

import org.junit.jupiter.api.Test;

import dataClass.CharInfo;

class HtmlBuilderTest {
  private final List<CharInfo> chars = List.of(new CharInfo("唯", "唯", "TextColor01", "#FF0000"));

  @Test
  void セリフの行に色のクラスを付けて_記号は文字として出す() {
    String html = HtmlBuilder.buildHtml("唯「<b>, & 」\n唯は笑った\n「誰？」\n\n梓「はい」", chars);
    assertTrue(html.contains("<main class=\"TextColor01\">唯「&lt;b&gt;, &amp; 」</main>"));
    assertTrue(html.contains("<main class=\"textColor00\">唯は笑った</main>"));
    assertTrue(html.contains("<main class=\"textColor00\">「誰？」</main>"));
    assertTrue(html.contains("<main class=\"textColor00\"></main>"));
    assertTrue(html.contains("<main class=\"textColor00\">梓「はい」</main>"));
  }
}
