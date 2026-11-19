package docseek.index;

import static org.junit.jupiter.api.Assertions.*;
import docseek.model.Document;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvertedIndexTest {

    private final Document d1 = new Document(1, "a.txt", "java search");
    private final Document d2 = new Document(2, "b.txt", "java index");
    private final Document d3 = new Document(3, "c.txt", "ranking");

    private InvertedIndex index;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
    }

    @Test
    void returnsDocumentsContainingTheWord() {
        index.add("java", d1);
        index.add("java", d2);
        index.add("ranking", d3);

        assertEquals(Set.of(d1, d2), index.get("java"));
        assertEquals(Set.of(d3), index.get("ranking"));
    }

    @Test
    void returnsEmptySetForUnknownWord() {
        index.add("java", d1);

        assertTrue(index.get("python").isEmpty());
    }

    @Test
    void sameWordAddedTwiceForSameDocumentIsStoredOnce() {
        index.add("java", d1);
        index.add("java", d1);

        assertEquals(1, index.get("java").size());
    }
}