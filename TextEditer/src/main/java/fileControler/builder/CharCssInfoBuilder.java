package fileControler.builder;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


import dataClass.CharInfo;
import pathControler.GetPath;

/**
 * CharacterInfoフォルダ内のファイル作成処理
 * @version 2021/01/05 1.0.0 新規作成
 * @since 1.0.0
 * @author wadamasaya
 */
public class CharCssInfoBuilder {

  /**
   * CharacterInfoフォルダ内の各タイトルファイルを、渡したリストの内容で更新
   * @param data
   * @param titleName
   * @version 2021/01/05 1.0.0 新規作成
   * @since 1.0.0
   * @author wadamasaya
   * @throws IOException
   */
  public static void charCssInfoBuilder(final List<CharInfo> charInfoList, final String titleName) throws IOException {
    List<String[]> rows = new ArrayList<>();
    for (CharInfo charInfo : charInfoList) {
      rows.add(new String[] { charInfo.getCharName(), charInfo.getCharInitial(), charInfo.getCssClassName(), charInfo.getCharColor() });
    }
    CsvBuilder.write(GetPath.getConfigPath() + "/CharacterInfo/" + titleName + ".csv", rows);
  }
}