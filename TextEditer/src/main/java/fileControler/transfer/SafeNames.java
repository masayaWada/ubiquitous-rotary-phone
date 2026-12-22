package fileControler.transfer;

import java.util.function.Predicate;

/**
 * 取り込みと書き出しで使う名前
 * @since 1.5.0
 */
public class SafeNames {
  private SafeNames() {
  }

  /** Windows でもファイル名に使える形にする */
  public static String forFile(String name) {
    String safe = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
    if (safe.length() > 80) {
      safe = safe.substring(0, Character.isHighSurrogate(safe.charAt(79)) ? 79 : 80);
    }
    safe = safe.replaceAll("[. ]+$", "").strip();
    if (safe.matches("(?i)(con|prn|aux|nul|com\\d|lpt\\d)(\\..*)?")) {
      safe = "_" + safe;
    }
    return safe.isEmpty() ? "無題" : safe;
  }

  /** 使われている名前なら「(2)」「(3)」…を付ける */
  public static String unused(String name, Predicate<String> used) {
    String candidate = name;
    for (int i = 2; used.test(candidate); i++) {
      candidate = name + " (" + i + ")";
    }
    return candidate;
  }
}
