package JavaFXSample.javafx;

import java.util.function.Function;

import javafx.scene.Node;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;

/**
 * 印と文字を並べた、一覧の 1 行
 * @since 1.3.0
 */
final class IconCell<T> extends ListCell<T> {
  private final Function<T, String> text;
  private final Function<T, Node> graphic;

  private IconCell(Function<T, String> text, Function<T, Node> graphic, Runnable onDoubleClick) {
    this.text = text;
    this.graphic = graphic;
    setOnMouseClicked(event -> {
      if (event.getClickCount() == 2 && !isEmpty()) {
        onDoubleClick.run();
      }
    });
  }

  static <T> void use(ListView<T> list, Function<T, String> text, Function<T, Node> graphic, Runnable onDoubleClick) {
    list.setCellFactory(view -> new IconCell<>(text, graphic, onDoubleClick));
  }

  @Override
  protected void updateItem(T item, boolean empty) {
    super.updateItem(item, empty);
    setText(empty || item == null ? null : text.apply(item));
    setGraphic(empty || item == null ? null : graphic.apply(item));
  }
}
