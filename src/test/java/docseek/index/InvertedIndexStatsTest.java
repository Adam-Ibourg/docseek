package docseek.index;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.model.Document;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InvertedIndexStatsTest {

    private static final double DELTA = 1e-9;

    private final Document d1 = new Document(1, "a.txt", "the java index java");
    private final Document d2 = new Document(2, "b.txt", "java is running");
    private final Document d3 = new Document(3, "c.txt", "search engine");

    private InvertedIndex index;
    private Indexer indexer;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
        indexer = new Indexer(TestAnalyzers.standard(), index);
        indexer.indexAll(List.of(d1, d2, d3));
    }

    @Test
    void countsDocumentsContainingATerm() {
        assertEquals(2, index.docFrequency("java"));
        assertEquals(1, index.docFrequency("index"));
        assertEquals(0, index.docFrequency("python"));
    }

    @Test
    void knowsTheLengthOfEachDocument() {
        assertEquals(3, index.docLength(d1));
        assertEquals(2, index.docLength(d2));
        assertEquals(2, index.docLength(d3));
    }

    @Test
    void computesTheAverageLength() {
        assertEquals(7.0 / 3, index.averageDocLength(), DELTA);
    }

    @Test
    void listsAllDocumentsAndTerms() {
        assertEquals(Set.of(d1, d2, d3), index.allDocuments());
        assertEquals(Set.of("java", "index", "run", "search", "engin"), index.terms());
    }

    @Test
    void emptyIndexHasZeroStats() {
        InvertedIndex empty = new InvertedIndex();

        assertEquals(0, empty.docCount());
        assertEquals(0.0, empty.averageDocLength(), DELTA);
        assertTrue(empty.allDocuments().isEmpty());
        assertTrue(empty.terms().isEmpty());
    }

    @Test
    void countsADocumentWithOnlyStopwords() {
        Document stopwords = new Document(4, "d.txt", "the and");
        indexer.index(stopwords);

        assertEquals(4, index.docCount());
        assertEquals(0, index.docLength(stopwords));
        assertTrue(index.allDocuments().contains(stopwords));
    }

    @Test
    void removeUpdatesAllStats() {
        index.remove(d1);

        assertEquals(2, index.docCount());
        assertEquals(Set.of(d2, d3), index.allDocuments());
        assertEquals(2.0, index.averageDocLength(), DELTA);
        assertEquals(1, index.docFrequency("java"));
        assertEquals(0, index.docLength(d1));
        assertEquals(0, index.termFrequency("java", d1));
    }

    @Test
    void removeDropsTermsWithNoDocumentsLeft() {
        index.remove(d1);

        assertFalse(index.terms().contains("index"));
        assertTrue(index.get("index").isEmpty());
    }

    @Test
    void removingAnUnknownDocumentChangesNothing() {
        index.remove(new Document(9, "z.txt", "java"));

        assertEquals(3, index.docCount());
        assertEquals(2, index.docFrequency("java"));
    }

    @Test
    void removeMatchesADocumentByPath() {
        index.remove(new Document(1, "a.txt", "python search"));

        assertEquals(Set.of(d2, d3), index.allDocuments());
        assertFalse(index.terms().contains("index"));
    }

    @Test
    void indexingADocumentTwiceDoesNotDuplicateIt() {
        indexer.index(d1);

        assertEquals(3, index.docCount());
        assertEquals(3, index.docLength(d1));
        assertEquals(2, index.get("java").size());
    }
}