package docseek.index;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.SimpleTokenizer;
import docseek.model.Document;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class IndexerTest {

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");

    private InvertedIndex index;
    private Indexer indexer;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
        indexer = new Indexer(new SimpleTokenizer(), index);
    }

    @Test
    void indexesOneDocument() {
        indexer.index(d1);

        assertEquals(Set.of(d1), index.get("java"));
        assertEquals(Set.of(d1), index.get("engine"));
    }

    @Test
    void indexesAllDocumentsOfTinyCorpus() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertEquals(Set.of(d1, d2), index.get("java"));
        assertEquals(Set.of(d1, d3), index.get("search"));
        assertEquals(Set.of(d2), index.get("index"));
        assertEquals(Set.of(d3), index.get("ranking"));
    }

    @Test
    void wordRepeatedInOneDocumentIsStoredOnce() {
        Document repeated = new Document(4, "d.txt", "java java java");
        indexer.index(repeated);

        assertEquals(Set.of(repeated), index.get("java"));
    }

    @Test
    void unknownWordReturnsEmptySet() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertTrue(index.get("python").isEmpty());
    }
}