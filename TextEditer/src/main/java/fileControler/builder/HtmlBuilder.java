package fileControler.builder;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import dataClass.CharInfo;
import fileControler.text.TextFileStore;
import pathControler.GetPath;

/**
 * 確認画面で表示するHTMLの作成
 * @since 1.0.0
 */
public class HtmlBuilder {
  private HtmlBuilder() {
  }

  public static void htmlBuilder(String text, List<CharInfo> charInfoList) throws IOException {
    TextFileStore.write(Path.of(GetPath.getConfigPath(), "SentenceCheck", "tmp.html"),
        buildHtml(text, charInfoList));
  }

  static String buildHtml(String text, List<CharInfo> charInfoList) {
    StringBuilder html = new StringBuilder("""
        <!DOCTYPE html>
        <html lang="ja">
          <head>
            <meta charset="UTF-8">
            <link rel="stylesheet" href="css/styleSheet.css">
            <title>CSS</title>
          </head>
          <body>
            <div>
        """);
    for (String line : text.split("\n")) {
      html.append("        <main class=\"").append(cssClassName(line, charInfoList)).append("\">")
          .append(escape(line)).append("</main>\n");
    }
    return html.append("    </div>\n  </body>\n</html>\n").toString();
  }

  /** 「名前「セリフ」」の行に、頭文字が同じキャラの色を付ける */
  private static String cssClassName(String line, List<CharInfo> charInfoList) {
    if (line.indexOf('「') > 0) {
      for (CharInfo charInfo : charInfoList) {
        if (line.substring(0, 1).equals(charInfo.getCharInitial())) {
          return charInfo.getCssClassName();
        }
      }
    }
    return "textColor00";
  }

  private static String escape(String line) {
    return line.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
