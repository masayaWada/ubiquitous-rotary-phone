package JavaFXSample.javafx;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Properties;

import javafx.scene.layout.Region;
import javafx.scene.shape.SVGPath;
import javafx.scene.transform.Scale;

/**
 * Lucide のアイコン。図形で描くので、拡大表示の画面でもぼやけない。色は app.css の .lucide-line で決める
 * @since 1.2.0
 */
public class LucideIcon extends Region {
  private static final double VIEW_BOX = 24;
  private static final Properties ICONS = load();

  private final SVGPath line = new SVGPath();
  private final Scale scale = new Scale();
  private String name;

  public LucideIcon() {
    getStyleClass().add("lucide-icon");
    line.getStyleClass().add("lucide-line");
    line.setManaged(false);
    line.getTransforms().add(scale);
    getChildren().add(line);
    setMouseTransparent(true);
    setSize(18);
  }

  public LucideIcon(String name) {
    this();
    setName(name);
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    String path = ICONS.getProperty(name);
    if (path == null) {
      throw new IllegalArgumentException("アイコンがありません: " + name);
    }
    this.name = name;
    line.setContent(path);
  }

  public double getSize() {
    return getPrefWidth();
  }

  public void setSize(double size) {
    setMinSize(size, size);
    setPrefSize(size, size);
    setMaxSize(size, size);
    scale.setX(size / VIEW_BOX);
    scale.setY(size / VIEW_BOX);
  }

  private static Properties load() {
    Properties icons = new Properties();
    try (InputStream in = LucideIcon.class.getResourceAsStream("lucide/icons.properties")) {
      icons.load(in);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return icons;
  }
}
