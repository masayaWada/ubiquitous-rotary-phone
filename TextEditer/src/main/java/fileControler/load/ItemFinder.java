package fileControler.load;

import java.util.List;

import dataClass.CharInfo;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;

/**
 * 一覧の中から対象を探す
 * @since 1.1.0
 */
public class ItemFinder {
  private ItemFinder() {
  }

  /** 画面で上から row 番目(1始まり)に出ているファイルの、全体の一覧での位置。なければ -1 */
  public static int indexOfRow(List<ItemInfo> items, String projectName, int row) {
    int count = 0;
    for (int i = 0; i < items.size(); i++) {
      if (projectName.equals(items.get(i).getParentFolderPath()) && ++count == row) {
        return i;
      }
    }
    return -1;
  }

  /** ファイルが入っているプロジェクト。なければ null */
  public static ProjectInfo projectOf(List<ProjectInfo> projects, String filePath) {
    for (ProjectInfo project : projects) {
      if (filePath.startsWith(project.getFolderPath() + "/")) {
        return project;
      }
    }
    return null;
  }

  /** まだ使われていない一番小さい番号のCSSクラス名(TextColor01 から) */
  public static String unusedCssClassName(List<CharInfo> charInfoList) {
    for (int num = 1;; num++) {
      String name = String.format("TextColor%02d", num);
      if (charInfoList.stream().noneMatch(c -> name.equals(c.getCssClassName()))) {
        return name;
      }
    }
  }
}
