package dataClass;

/**
 * 読者が変えられる名前
 * @param label 呼び方(「名字」「あだ名」など)
 * @param symbol 本文に書く、投稿先の記号
 * @param sample 表示で確かめるときの仮の名前
 * @param color セリフの色
 * @since 1.4.0
 */
public record DreamName(String label, String symbol, String sample, String color) {
  /** 表示に出す名前。仮の名前がなければ呼び方で代える */
  public String shown() {
    return sample.isBlank() ? label : sample;
  }

  public DreamName withSample(String newSample) {
    return new DreamName(label, symbol, newSample, color);
  }
}
