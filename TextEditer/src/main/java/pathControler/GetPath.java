package pathControler;

import java.io.File;

/**
 * データの置き場所
 * @since 1.0.0
 */
public class GetPath {
  private GetPath() {
  }

  /** 配布版(exe)は exe と同じフォルダ、jar は jar と同じフォルダの config */
  public static String getConfigPath() {
    String fixed = System.getProperty("texteditor.config");
    if (fixed != null) {
      return fixed;
    }
    String exe = System.getProperty("jpackage.app-path");
    File parent = exe != null ? new File(exe).getParentFile() : ClassPathLocator.getLocation().getParentFile();
    // Linux の配布版は bin の中に実行ファイルがあるので、その 1 つ上に置く
    if (exe != null && "bin".equals(parent.getName())) {
      parent = parent.getParentFile();
    }
    return parent.getPath() + "/config";
  }
}
