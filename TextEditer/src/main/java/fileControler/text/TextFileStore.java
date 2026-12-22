package fileControler.text;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * 文章ファイルの読み書き。中身は加工しない(改行の種類だけ、画面は \n、ファイルは \r\n にそろえる)
 * @since 1.1.0
 */
public class TextFileStore {
  // 1.0.1 までは OS の文字コードで保存していた(Windows では MS932)
  private static final Charset OLD_WINDOWS = Charset.forName("MS932");

  private TextFileStore() {
  }

  public static String read(Path path) throws IOException {
    return decode(Files.readAllBytes(path));
  }

  /** BOM があれば UTF-16、UTF-8 として正しければ UTF-8、そうでなければ MS932 として読む */
  public static String decode(byte[] bytes) {
    if (bytes.length >= 2 && (bytes[0] == -1 && bytes[1] == -2 || bytes[0] == -2 && bytes[1] == -1)) {
      return normalize(new String(bytes, StandardCharsets.UTF_16));
    }
    String text;
    try {
      text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString();
    } catch (CharacterCodingException e) {
      text = new String(bytes, OLD_WINDOWS);
    }
    if (text.startsWith("\uFEFF")) {
      text = text.substring(1);
    }
    return normalize(text);
  }

  /** 途中で止まっても元のファイルが壊れないよう、別名に書いてから置き換える */
  public static void write(Path path, String text) throws IOException {
    Path tmp = path.resolveSibling(path.getFileName() + ".saving");
    try {
      Files.writeString(tmp, normalize(text).replace("\n", "\r\n"), StandardCharsets.UTF_8);
      try {
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException e) {
        Files.move(tmp, path, StandardCopyOption.REPLACE_EXISTING);
      }
    } finally {
      Files.deleteIfExists(tmp);
    }
  }

  private static String normalize(String text) {
    return text.replace("\r\n", "\n").replace('\r', '\n');
  }
}
