package fileControler.builder;


import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


import dataClass.ProjectInfo;
import pathControler.GetPath;

/**
 * ProjectInfoファイル作成処理
 * @version 2021/01/05 1.0.0 新規作成
 * @since 1.0.0
 * @author wadamasaya
 */
public class ProjectInfoBuilder {

  public static void projectInfoBuilder(List<ProjectInfo> dataInfoList) throws IOException {
    // TODO ファイルパスはpropertieファイルで管理
    List<String[]> rows = new ArrayList<>();
    for (ProjectInfo dataInfo : dataInfoList) {
      rows.add(new String[] { dataInfo.getProjectName(), dataInfo.getFolderPath(), dataInfo.getProjectInfoPath() });
    }
    CsvBuilder.write(GetPath.getConfigPath() + "/ProjectInfo.csv", rows);
  }
}