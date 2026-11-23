package docseek.index;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.SimpleTokenizer;
import docseek.model.Document;
import java.util.List;
import java.util.Map;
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

        assertEquals(Map.of(d1, 1L), index.get("java"));
        assertEquals(Map.of(d1, 1L), index.get("engine"));
    }

    @Test
    void indexesAllDocumentsOfTinyCorpus() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertEquals(Map.of(d1, 1L, d2, 1L), index.get("java"));
        assertEquals(Map.of(d1, 1L, d3, 1L), index.get("search"));
        assertEquals(Map.of(d2, 1L), index.get("index"));
        assertEquals(Map.of(d3, 1L), index.get("ranking"));
        assertEquals(3, index.docCount());
    }

    @Test
    void termRepeatedInOneDocumentIsCounted() {
        Document repeated = new Document(4, "d.txt", "java java java");
        indexer.index(repeated);

        assertEquals(Map.of(repeated, 3L), index.get("java"));
        assertEquals(3, index.termFrequency("java", repeated));
    }

    @Test
    void termIsCountedWhateverItsCase() {
        Document mixed = new Document(5, "e.txt", "Java JAVA java");
        indexer.index(mixed);

        assertEquals(3, index.termFrequency("java", mixed));
    }

    @Test
    void unknownTermReturnsEmptyMap() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertTrue(index.get("python").isEmpty());
    }
}
