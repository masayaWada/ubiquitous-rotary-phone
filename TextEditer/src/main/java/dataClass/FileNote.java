package dataClass;

/**
 * 話ごとの状態とメモ
 * @since 1.4.0
 */
public record FileNote(Status status, String memo) {
  public static final FileNote EMPTY = new FileNote(Status.DRAFT, "");

  public enum Status {
    DRAFT("下書き"), DONE("完成"), POSTED("投稿済み");

    private final String label;

    Status(String label) {
      this.label = label;
    }

    @Override
    public String toString() {
      return label;
    }
  }
}
