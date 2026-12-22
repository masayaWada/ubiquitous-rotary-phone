package fileControler.transfer;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import dataClass.FileNote;
import fileControler.text.TextFileStore;
import fileControler.transfer.Library.Story;
import fileControler.transfer.Library.Work;

/**
 * 普通の文章(.txt)の書き出しと取り込み
 * @since 1.5.0
 */
public class TextFiles {
  private TextFiles() {
  }

  /**
   * 選んだ場所に作品名のフォルダを作り、1 話 1 ファイルで書く
   * @param sample 記号を仮の名前に置き換えるなら true
   * @return 作ったフォルダ
   */
  public static Path write(Path parent, Work work, boolean sample) throws IOException {
    Path folder = parent.resolve(
        SafeNames.unused(SafeNames.forFile(work.name()), name -> Files.exists(parent.resolve(name))));
    Files.createDirectory(folder);
    int digits = Math.max(2, String.valueOf(work.stories().size()).length());
    int number = 0;
    for (Story story : work.stories()) {
      number++;
      String name = String.format("%0" + digits + "d_%s.txt", number, SafeNames.forFile(story.name()));
      TextFileStore.write(folder.resolve(name),
          sample ? NameConverter.toSample(story.text(), work.names()) : story.text());
    }
    return folder;
  }

  /** ファイル名(.txt を除く)を話の名前にする */
  public static Story read(Path file) throws IOException {
    String name = file.getFileName().toString().replaceFirst("(?i)\\.txt$", "");
    return new Story(name.isBlank() ? "無題" : name, FileNote.EMPTY, TextFileStore.read(file));
  }
}
