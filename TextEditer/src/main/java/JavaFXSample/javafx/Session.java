package JavaFXSample.javafx;

import java.io.IOException;

import converter.CharConverter;
import dataClass.ItemInfo;
import dataClass.ProjectInfo;
import fileControler.builder.PropertiesBuilder;
import fileControler.load.FolderInfoLoader;
import fileControler.load.ProjectInfoLoader;
import fileControler.load.PropertiesLoader;

/**
 * いま開いているプロジェクトとファイル。プロジェクトは次の起動でも開けるように名前を残す
 * @since 1.3.0
 */
final class Session {
  private static ProjectInfo project;
  private static ItemInfo file;

  private Session() {
  }

  static ProjectInfo getProject() {
    return project;
  }

  static void setProject(ProjectInfo newProject) throws IOException {
    project = newProject;
    PropertiesBuilder.tmpDataBuilder(newProject == null ? "" : newProject.getProjectName());
  }

  static ItemInfo getFile() {
    return file;
  }

  static void setFile(ItemInfo newFile) {
    file = newFile;
  }

  /** 前回のプロジェクトを開き直す。保護されているものは開かない */
  static void restore() throws IOException {
    project = null;
    file = null;
    String name = CharConverter.nullMask(PropertiesLoader.tmpDataLoader()[0]);
    for (ProjectInfo candidate : ProjectInfoLoader.projectInfoLoader()) {
      if (candidate.getProjectName().equals(name)
          && !FolderInfoLoader.folderInfoLoader(candidate.getProjectInfoPath()).getLockFlg()) {
        project = candidate;
      }
    }
  }
}
