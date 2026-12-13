package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class PlacesTest {

    private final Path m111 = Path.of("notes", "M111").toAbsolutePath();

    @Test
    void underARootGivesTheRootThenTheSubfolders() {
        Path file = m111.resolve("week9").resolve("ranking.md");
        assertEquals("M111 / week9", Places.place(file, List.of(m111)));
    }

    @Test
    void fileRightInTheRootGivesTheRootName() {
        assertEquals("M111", Places.place(m111.resolve("notes.md"), List.of(m111)));
    }

    @Test
    void notUnderARootGivesTheFullFolder() {
        Path other = Path.of("elsewhere").toAbsolutePath();
        assertEquals(other.toString(), Places.place(other.resolve("a.txt"), List.of(m111)));
    }
}
