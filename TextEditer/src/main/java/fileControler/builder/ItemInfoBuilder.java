package fileControler.builder;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


import dataClass.ItemInfo;
import pathControler.GetPath;

/**
 * FileInfoファイル作成処理
 * @version 2021/01/05 1.0.0 新規作成
 * @since 1.0.0
 * @author wadamasaya
 */
public class ItemInfoBuilder {

  public static void itemInfoBuilder(List<ItemInfo> dataInfoList) throws IOException {
    // TODO ファイルパスはpropertieファイルで管理
    List<String[]> rows = new ArrayList<>();
    for (ItemInfo dataInfo : dataInfoList) {
      rows.add(new String[] { dataInfo.getFileName(), dataInfo.getParentFolderPath(), dataInfo.getFilePath() });
    }
    CsvBuilder.write(GetPath.getConfigPath() + "/FileInfo.csv", rows);
  }
}