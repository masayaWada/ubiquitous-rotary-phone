package fileControler.builder;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import dataClass.CharInfo;
import pathControler.GetPath;

/**
 * CSSファイル作成処理
 * @version 2021/01/05 1.0.0 新規作成
 * @since 1.0.0
 * @author wadamasaya
 */
public class CssBuilder {

  public static void cssBuilder(List<CharInfo> a) throws IOException {
    // TODO ファイルパスはpropertieファイルで管理
    File cssFile = new File(GetPath.getConfigPath() + "/SentenceCheck/css/styleSheet.css");
    FileWriter filewriter = new FileWriter(cssFile, StandardCharsets.UTF_8);

    // body,div,各キャラのCSSを作成
    bodyBuilder(filewriter);
    divBuilder(filewriter);
    for (CharInfo c : a) {
      classBuilder(filewriter, c);
    }

    // 追記した内容を上書きし、ファイルを閉じる
    filewriter.flush();
    filewriter.close();
  }

  /**
   * body部分のCSSを作成
   * @param filewriter ファイルライター
   * @throws IOException
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   */
  private static void bodyBuilder(FileWriter filewriter) throws IOException {
    filewriter.write("body {" + "\r\n");
    filewriter.write("    background: #eeeeee;" + "\r\n");
    filewriter.write("    font-family: Meiryo;" + "\r\n");
    filewriter.write("}" + "\r\n");
  }

  /**
   * div部分のCSSを作成
   * @param filewriter ファイルライター
   * @throws IOException
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   */
  private static void divBuilder(FileWriter filewriter) throws IOException {
    filewriter.write("div {" + "\r\n");
    filewriter.write("    background: #eeeeee;" + "\r\n");
    filewriter.write("    padding: 5px;" + "\r\n");
    filewriter.write("    text-align: left;" + "\r\n");
    filewriter.write("    border: 1px solid #a9a9a9" + "\r\n");
    filewriter.write("    font-size: 10px;" + "\r\n");
    filewriter.write("}" + "\r\n");
  }

  /**
   * 各キャラのCSSを生成
   * @param filewriter ファイルライター
   * @throws IOException
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   */
  public static void classBuilder(FileWriter filewriter, CharInfo charCssInfo) throws IOException {
    filewriter.write("." + charCssInfo.getCssClassName() + " {" + "\r\n");
    filewriter.write("  	color: " + charCssInfo.getCharColor() + ";" + "\r\n");
    filewriter.write("}" + "\r\n");
  }
}