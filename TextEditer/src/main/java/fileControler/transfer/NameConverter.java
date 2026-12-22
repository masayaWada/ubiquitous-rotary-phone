package fileControler.transfer;

import java.util.Comparator;
import java.util.List;
import java.util.function.Function;
import java.util.function.UnaryOperator;

import dataClass.DreamName;

/**
 * 名前変換の記号の置き換え
 * @since 1.5.0
 */
public class NameConverter {
  private NameConverter() {
  }

  /** 記号を仮の名前にした文章 */
  public static String toSample(String text, List<DreamName> names) {
    return convert(text, names, plain -> plain, DreamName::shown);
  }

  /** 記号とそれ以外を別々に変える。長い記号を先に探すので、記号が別の記号を含んでいてもよい */
  public static String convert(String text, List<DreamName> names, UnaryOperator<String> plain,
      Function<DreamName, String> replaced) {
    StringBuilder result = new StringBuilder();
    int from = 0;
    for (int i = 0; i < text.length();) {
      int at = i;
      DreamName name = names.stream().filter(n -> text.startsWith(n.symbol(), at))
          .max(Comparator.comparingInt(n -> n.symbol().length())).orElse(null);
      if (name == null) {
        i++;
        continue;
      }
      result.append(plain.apply(text.substring(from, i))).append(replaced.apply(name));
      i += name.symbol().length();
      from = i;
    }
    return result.append(plain.apply(text.substring(from))).toString();
  }
}
