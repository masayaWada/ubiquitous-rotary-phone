# てみぃエディター 1.1.0 作業計画

設計: `docs/superpowers/specs/2026-12-22-texteditor-1.1.0-design.md`

- [x] 1. 保存と読み込み: `TextFileStore.read/write`、`CsvLoader`・`CsvBuilder`（カンマ入りの名前は引用符で囲む）。テスト: カンマ、空行、末尾の改行、MS932、BOM
- [x] 2. 移行前の控え: `ConfigBackup.backupOnce`。テスト: 1 回だけ、新規では作らない、中身が同じ
- [x] 3. 画面の不具合（設計の 2〜8）。テスト: `ScreenTest` が実際の画面を動かして確かめる
- [x] 4. ビルド: `pom.xml`（Java 25・JavaFX 25）、`Launcher`、画面の定義を `src/main/resources` へ
- [x] 5. GitHub Actions: Linux でテスト、Windows でテスト・exe の作成・起動の確認
- [ ] 6. README、`ComeKanri` と `target` の削除、`master` への PR
