package fileControler.store;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import dataClass.DreamName;
import dataClass.FileNote;
import dataClass.FileNote.Status;

class StoreTest {
  @TempDir
  Path dir;

  @Test
  void 記号やメモに特別な文字があっても元どおりに読める() throws Exception {
    System.setProperty("texteditor.config", dir.toString());
    Files.createDirectories(dir.resolve("DreamName"));
    Files.createDirectories(dir.resolve("FileNote"));
    assertTrue(DreamNameStore.load("p1").isEmpty());
    assertTrue(FileNoteStore.load("p1").isEmpty());

    List<DreamName> names = List.of(new DreamName("名,前", "\"#n,1#\"", "", "#C11574"), new DreamName("名字", "[n]", "桜\"", "#000000"));
    DreamNameStore.save("p1", names);
    assertEquals(names, DreamNameStore.load("p1"));

    Map<String, FileNote> notes = Map.of("p1/a.csv", new FileNote(Status.POSTED, "伏線, \"鍵\"\n\\n は文字\n"));
    FileNoteStore.save("p1", notes);
    assertEquals(notes, FileNoteStore.load("p1"));
    FileNoteStore.save("p1", Map.of("p1/a.csv", FileNote.EMPTY));
    assertTrue(FileNoteStore.load("p1").isEmpty());
  }
}
