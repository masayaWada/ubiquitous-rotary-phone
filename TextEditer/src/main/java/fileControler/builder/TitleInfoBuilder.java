package fileControler.builder;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


import dataClass.TitleInfo;
import pathControler.GetPath;

/**
 *
 *
 * @version 2021/01/05 1.0.0 新規作成
 * @since 1.0.0
 * @author wadamasaya
 */
public class TitleInfoBuilder {

  public static void itemInfoBuilder(List<TitleInfo> titleInfoList) throws IOException {
    // TODO ファイルパスはpropertieファイルで管理
    List<String[]> rows = new ArrayList<>();
    for (TitleInfo titleInfo : titleInfoList) {
      rows.add(new String[] { titleInfo.getTitle(), titleInfo.getFilePath() });
    }
    CsvBuilder.write(GetPath.getConfigPath() + "/TitleInfo.csv", rows);
  }
}