package JavaFXSample.javafx;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import dataClass.TitleInfo;
import fileControler.builder.CharCssInfoBuilder;
import fileControler.builder.TitleInfoBuilder;
import fileControler.load.TitleInfoLoader;

/**
 * タイトルの追加。タイトルを選ぶ画面のどこからでも使う
 * @since 1.3.0
 */
final class Titles {
  private Titles() {
  }

  static List<String> names() throws IOException {
    return TitleInfoLoader.titleInfoLoader().stream().map(TitleInfo::getTitle).toList();
  }

  /** @return 追加したタイトル。取り消したら空 */
  static Optional<String> add() throws IOException {
    List<TitleInfo> titles = TitleInfoLoader.titleInfoLoader();
    Optional<String> name = Dialogs.name("追加するタイトルを入力してください。", "clapperboard", "", value -> check(value, titles));
    if (name.isPresent()) {
      CharCssInfoBuilder.charCssInfoBuilder(List.of(), name.get());
      titles.add(new TitleInfo(name.get(), name.get() + ".csv"));
      TitleInfoBuilder.itemInfoBuilder(titles);
    }
    return name;
  }

  private static String check(String name, List<TitleInfo> titles) {
    // タイトルはそのままファイル名になる
    if (name.matches(".*[\\\\/:*?\"<>|].*") || name.endsWith(".") || name.endsWith(" ")) {
      return "\\ / : * ? \" < > | と、末尾の「.」や空白は使えません。";
    }
    return titles.stream().anyMatch(t -> t.getTitle().equalsIgnoreCase(name)) ? "同じ名前のタイトルがあります。" : null;
  }
}
