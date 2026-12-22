package fileControler.backup;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigBackupTest {
  @TempDir
  Path dir;

  @Test
  void 以前のデータは最初の1回だけ丸ごと写す() throws Exception {
    Path config = dir.resolve("config");
    Files.createDirectories(config.resolve("TextFolder/2021"));
    byte[] old = { (byte) 0x82, (byte) 0xA0, 0x2C };
    Files.write(config.resolve("TextFolder/2021/a.csv"), old);

    Path backup = ConfigBackup.backupOnce(config);
    assertArrayEquals(old, Files.readAllBytes(backup.resolve("TextFolder/2021/a.csv")));
    assertNull(ConfigBackup.backupOnce(config));
    assertEquals(2, dir.toFile().list().length);
  }

  @Test
  void 新しく使い始めるときは控えを作らない() throws Exception {
    assertNull(ConfigBackup.backupOnce(dir.resolve("config")));
    assertEquals(1, dir.toFile().list().length);
  }
}
