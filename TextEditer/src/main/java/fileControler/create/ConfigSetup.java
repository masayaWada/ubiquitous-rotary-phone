package fileControler.create;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import fileControler.backup.ConfigBackup;
import pathControler.GetPath;

/**
 * 起動したときに、データのフォルダとファイルをそろえる
 * @since 1.3.0
 */
public class ConfigSetup {
  private ConfigSetup() {
  }

  public static void prepare() throws IOException {
    Path config = Path.of(GetPath.getConfigPath());
    // 1.0.1 までのデータがあれば、触る前に控えを取る
    ConfigBackup.backupOnce(config);
    for (String folder : new String[] { "CharacterInfo", "FolderInfo", "TextFolder", "DreamName", "FileNote" }) {
      Files.createDirectories(config.resolve(folder));
    }
    for (String file : new String[] { "FileInfo.csv", "ProjectInfo.csv", "TitleInfo.csv", "TmpData.properties" }) {
      if (!Files.exists(config.resolve(file))) {
        Files.createFile(config.resolve(file));
      }
    }
  }
}
