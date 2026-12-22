package JavaFXSample.javafx;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import fileControler.transfer.WorkFile;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.FileChooser.ExtensionFilter;

/**
 * ファイルを選ぶ OS の画面。取り消されたら null か空。テストでは差し替える
 * @since 1.5.0
 */
class FilePicker {
  static FilePicker current = new FilePicker();
  /** 前に選んだ場所から始める */
  private static File last;

  Path saveWorkFile(String name) {
    FileChooser chooser = chooser("作品ファイルの保存先");
    chooser.setInitialFileName(name + WorkFile.EXTENSION);
    chooser.getExtensionFilters().add(new ExtensionFilter("作品ファイル", "*" + WorkFile.EXTENSION));
    File file = chooser.showSaveDialog(App.getScene().getWindow());
    if (file == null) {
      return null;
    }
    last = file.getParentFile();
    // Linux では拡張子が自動で付かない。付けた名前がすでにあるときは、上書きを確認していないので別の名前にする
    if (!file.getName().toLowerCase().endsWith(WorkFile.EXTENSION)) {
      String base = file.getPath();
      file = new File(base + WorkFile.EXTENSION);
      for (int i = 2; file.exists(); i++) {
        file = new File(base + " (" + i + ")" + WorkFile.EXTENSION);
      }
    }
    return file.toPath();
  }

  Path folder() {
    DirectoryChooser chooser = new DirectoryChooser();
    chooser.setTitle("テキストを書き出す場所");
    chooser.setInitialDirectory(start());
    File folder = chooser.showDialog(App.getScene().getWindow());
    if (folder == null) {
      return null;
    }
    last = folder;
    return folder.toPath();
  }

  List<Path> open() {
    FileChooser chooser = chooser("取り込むファイル");
    chooser.getExtensionFilters().addAll(
        new ExtensionFilter("作品ファイルとテキスト", "*" + WorkFile.EXTENSION, "*.txt", "*.TXT"),
        new ExtensionFilter("すべてのファイル", "*.*"));
    List<File> files = chooser.showOpenMultipleDialog(App.getScene().getWindow());
    if (files == null || files.isEmpty()) {
      return List.of();
    }
    last = files.get(0).getParentFile();
    return files.stream().map(File::toPath).toList();
  }

  private static FileChooser chooser(String title) {
    FileChooser chooser = new FileChooser();
    chooser.setTitle(title);
    chooser.setInitialDirectory(start());
    return chooser;
  }

  private static File start() {
    if (last != null && last.isDirectory()) {
      return last;
    }
    File home = new File(System.getProperty("user.home"));
    File documents = new File(home, "Documents");
    return documents.isDirectory() ? documents : home.isDirectory() ? home : null;
  }
}
