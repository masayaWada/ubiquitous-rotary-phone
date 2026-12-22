package JavaFXSample.javafx;

import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/**
 * ボタンの中身: アイコン・文字・ショートカットのキー
 * @since 1.3.0
 */
public class KeyCaption extends HBox {
  private final LucideIcon icon = new LucideIcon();
  private final Label text = new Label();
  private final Label key = new Label();

  public KeyCaption() {
    getStyleClass().add("key-caption");
    text.getStyleClass().add("caption");
    key.getStyleClass().add("key");
    text.managedProperty().bind(text.textProperty().isNotEmpty());
    key.managedProperty().bind(key.visibleProperty());
    getChildren().addAll(icon, text, key);
    setMouseTransparent(true);
  }

  public String getIcon() {
    return icon.getName();
  }

  public void setIcon(String name) {
    icon.setName(name);
  }

  public String getText() {
    return text.getText();
  }

  public void setText(String value) {
    text.setText(value);
  }

  public String getKey() {
    return key.getText();
  }

  public void setKey(String value) {
    key.setText(value);
  }

  /** いまキーが効かないときは隠す */
  void showKey(boolean shown) {
    key.setVisible(shown);
  }
}
