package fileControler.builder;

import java.util.List;
import java.util.stream.Stream;

import dataClass.CharInfo;
import dataClass.DreamName;
import fileControler.transfer.NameConverter;

/**
 * 色を付けた表示の HTML の作成
 * @since 1.0.0
 */
public class HtmlBuilder {
  private HtmlBuilder() {
  }

  public static String page() {
    return """
        <!DOCTYPE html>
        <html lang="ja">
          <head>
            <meta charset="UTF-8">
            <style>
              body {
                margin: 0;
                padding: 10px 14px;
                background: #ffffff;
                color: #1f2433;
                font-family: "Yu Gothic UI", "Meiryo", "Hiragino Sans", "Noto Sans CJK JP", sans-serif;
                font-size: 15px;
                line-height: 1.8;
                overflow-wrap: anywhere;
              }
              p { margin: 0; min-height: 1.8em; white-space: pre-wrap; }
              .name { border-bottom: 1px dotted #8b92a5; }
            </style>
          </head>
          <body></body>
        </html>
        """;
  }

  /** 開いているページの本文を入れ替えるスクリプト */
  public static String updateScript(String text, List<CharInfo> characters, List<DreamName> names) {
    String html = lines(text, characters, names).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n")
        .replace("\r", "\\r").replace("\u2028", "\\u2028").replace("\u2029", "\\u2029");
    return "document.body.innerHTML = \"" + html + "\";";
  }

  static String lines(String text, List<CharInfo> characters, List<DreamName> names) {
    StringBuilder html = new StringBuilder();
    for (String line : text.split("\n", -1)) {
      String color = colorOf(line, characters, names);
      html.append(color == null ? "<p>" : "<p style=\"color:" + color + "\">").append(NameConverter.convert(line, names, HtmlBuilder::escape,
          name -> "<span class=\"name\">" + escape(name.shown()) + "</span>")).append("</p>");
    }
    return html.toString();
  }

  /** 「名前「セリフ」」の行の色。名前が同じキャラ、名前変換の記号、頭文字が同じキャラの順に探す(名前を略して書いた行のため) */
  private static String colorOf(String line, List<CharInfo> characters, List<DreamName> names) {
    int bracket = line.indexOf('「');
    if (bracket <= 0) {
      return null;
    }
    String name = line.substring(0, bracket).strip();
    String color = Stream.of(
        characters.stream().filter(c -> c.getCharName().equals(name)).map(CharInfo::getCharColor),
        names.stream().filter(n -> name.startsWith(n.symbol())).map(DreamName::color),
        characters.stream().filter(c -> name.startsWith(c.getCharInitial())).map(CharInfo::getCharColor))
        .flatMap(colors -> colors).findFirst().orElse("");
    return color.matches("#[0-9A-Fa-f]{6}") ? color : null;
  }

  private static String escape(String line) {
    return line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
