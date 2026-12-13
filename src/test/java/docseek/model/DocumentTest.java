package docseek.model;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DocumentTest {

    @Test
    void storesIdPathAndText() {
        Document d = new Document(1, "docs/test.txt", "this is a test");

        assertEquals(1, d.id());
        assertEquals(Path.of("docs/test.txt").toAbsolutePath(), d.path());
        assertEquals("this is a test", d.text());
    }

    @Test
    void documentsWithTheSameValuesAreEqual() {
        Document d1 = new Document(1, "docs/test.txt", "this is a test");
        Document d2 = new Document(1, "docs/test.txt", "this is a test");

        assertEquals(d1, d2);
        assertEquals(d1.hashCode(), d2.hashCode());
    }

    @Test
    void rejectsNullPath() {
        assertThrows(NullPointerException.class, () -> new Document(1, (Path) null, "hello"));
        assertThrows(NullPointerException.class, () -> new Document(1, (String) null, "hello"));
    }

    @Test
    void rejectsNullText() {
        assertThrows(NullPointerException.class, () -> new Document(1, "docs/test.txt", null));
    }

    // path is stored in one form, whatever way it was written

    @Test
    void pathIsAbsolute() {
        assertTrue(new Document(1, "docs/test.txt", "").path().isAbsolute());
    }

    @Test
    void relativeAndAbsolutePathAreTheSame() {
        String absolute = Path.of("docs/test.txt").toAbsolutePath().toString();

        assertEquals(
                new Document(1, "docs/test.txt", "").path(),
                new Document(1, absolute, "").path());
    }

    @Test
    void dotsInThePathAreRemoved() {
        assertEquals(
                new Document(1, "docs/test.txt", "").path(),
                new Document(1, "./docs/../docs/./test.txt", "").path());
    }

    @Test
    void stringAndPathConstructorsGiveTheSameDocument() {
        assertEquals(
                new Document(1, "docs/test.txt", "hello"),
                new Document(1, Path.of("docs/test.txt"), "hello"));
    }
}
