package docseek.index;

import static org.junit.jupiter.api.Assertions.*;
import docseek.model.Document;
import docseek.model.Posting;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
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

    private Set<Document> documentsOf(List<Posting> postings) {
        return postings.stream().map(Posting::getDocument).collect(Collectors.toSet());
    }

    @Test
    void returnsPostingsOfDocumentsContainingTheTerm() {
        index.add("java", new Posting(d1, List.of(0)));
        index.add("java", new Posting(d2, List.of(0, 1)));
        index.add("ranking", new Posting(d3, List.of(0)));

        assertEquals(Set.of(d1, d2), documentsOf(index.get("java")));
        assertEquals(Set.of(d3), documentsOf(index.get("ranking")));
    }

    @Test
    void keepsThePositionsOfEachPosting() {
        index.add("java", new Posting(d2, List.of(0, 1)));

        assertEquals(List.of(0, 1), index.get("java").get(0).getPositions());
    }

    @Test
    void returnsEmptyListForUnknownTerm() {
        index.add("java", new Posting(d1, List.of(0)));

        assertTrue(index.get("python").isEmpty());
    }

    @Test
    void returnedListCannotBeModified() {
        index.add("java", new Posting(d1, List.of(0)));

        assertThrows(UnsupportedOperationException.class,
                () -> index.get("java").add(new Posting(d2, List.of(0))));
    }

    @Test
    void docCountIsZeroForEmptyIndex() {
        assertEquals(0, index.docCount());
    }

    @Test
    void docCountCountsEachDocumentOnce() {
        index.add("java", new Posting(d1, List.of(0)));
        index.add("search", new Posting(d1, List.of(1)));
        index.add("java", new Posting(d2, List.of(0, 1)));
        index.add("index", new Posting(d2, List.of(2)));
        index.add("ranking", new Posting(d3, List.of(0)));

        assertEquals(3, index.docCount());
    }

    @Test
    void termFrequencyIsTheNumberOfPositions() {
        index.add("java", new Posting(d2, List.of(0, 1)));

        assertEquals(2, index.termFrequency("java", d2));
    }

    @Test
    void termFrequencyIsZeroForUnknownTerm() {
        index.add("java", new Posting(d1, List.of(0)));

        assertEquals(0, index.termFrequency("python", d1));
    }

    @Test
    void termFrequencyIsZeroForDocumentWithoutTheTerm() {
        index.add("java", new Posting(d1, List.of(0)));
        index.add("ranking", new Posting(d3, List.of(0)));

        assertEquals(0, index.termFrequency("java", d3));
    }
}
