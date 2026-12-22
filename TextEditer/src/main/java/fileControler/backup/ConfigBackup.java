package fileControler.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import date.GetDate;

/**
 * 1.1.0 で初めて開くときに、それまでのデータを丸ごと写しておく
 * @since 1.1.0
 */
public class ConfigBackup {
  static final String MARKER = "DataVersion.txt";

  private ConfigBackup() {
  }

  /** @return 作った控えのフォルダ。作る必要がなければ null */
  public static Path backupOnce(Path config) throws IOException {
    if (Files.exists(config.resolve(MARKER))) {
      return null;
    }
    Path backup = null;
    if (Files.isDirectory(config)) {
      String name = "config-backup-" + GetDate.getNowDate();
      backup = config.resolveSibling(name);
      // 途中で止まった写しを、完全な控えと取り違えないようにする
      Path working = config.resolveSibling(name + ".copying");
      copy(config, working);
      Files.move(working, backup);
    }
    Files.createDirectories(config);
    Files.writeString(config.resolve(MARKER), "1.1.0\r\n");
    return backup;
  }

  private static void copy(Path from, Path to) throws IOException {
    List<Path> paths;
    try (Stream<Path> walk = Files.walk(from)) {
      paths = walk.toList();
    }
    for (Path path : paths) {
      Files.copy(path, to.resolve(from.relativize(path).toString()));
    }
  }
}
