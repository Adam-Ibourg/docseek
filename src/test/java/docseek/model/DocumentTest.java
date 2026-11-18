package docseek.model;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class DocumentTest {

    @Test
    void storesIdPathAndText() {
        Document d = new Document(1, "docs/test.txt", "this is a test");

        assertEquals(1, d.id());
        assertEquals("docs/test.txt", d.path());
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
        assertThrows(NullPointerException.class, () -> new Document(1, null, "hello"));
    }

    @Test
    void rejectsNullText() {
        assertThrows(NullPointerException.class, () -> new Document(1, "docs/test.txt", null));
    }
}
