package docseek.index;

import static org.junit.jupiter.api.Assertions.*;
import docseek.model.Document;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvertedIndexTest {

    private final Document d1 = new Document(1, "a.txt", "java search");
    private final Document d2 = new Document(2, "b.txt", "java java index");
    private final Document d3 = new Document(3, "c.txt", "ranking");

    private InvertedIndex index;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
    }

    @Test
    void returnsDocumentsContainingTheTermWithTheirCount() {
        index.add("java", 1, d1);
        index.add("java", 2, d2);
        index.add("ranking", 1, d3);

        assertEquals(Map.of(d1, 1L, d2, 2L), index.get("java"));
        assertEquals(Map.of(d3, 1L), index.get("ranking"));
    }

    @Test
    void returnsEmptyMapForUnknownTerm() {
        index.add("java", 1, d1);

        assertTrue(index.get("python").isEmpty());
    }

    @Test
    void sameTermAddedTwiceForSameDocumentKeepsOneEntry() {
        index.add("java", 1, d1);
        index.add("java", 1, d1);

        assertEquals(1, index.get("java").size());
    }

    @Test
    void docCountIsZeroForEmptyIndex() {
        assertEquals(0, index.docCount());
    }

    @Test
    void docCountCountsEachDocumentOnce() {
        index.add("java", 1, d1);
        index.add("search", 1, d1);
        index.add("java", 2, d2);
        index.add("ranking", 1, d3);

        assertEquals(3, index.docCount());
    }

    @Test
    void termFrequencyReturnsTheCount() {
        index.add("java", 2, d2);

        assertEquals(2, index.termFrequency("java", d2));
    }

    @Test
    void termFrequencyIsZeroForUnknownTerm() {
        index.add("java", 1, d1);

        assertEquals(0, index.termFrequency("python", d1));
    }

    @Test
    void termFrequencyIsZeroForDocumentWithoutTheTerm() {
        index.add("java", 1, d1);
        index.add("ranking", 1, d3);

        assertEquals(0, index.termFrequency("java", d3));
    }
}
