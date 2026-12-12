package docseek.index;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.*;
import docseek.model.Document;
import docseek.model.Posting;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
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
        Analyzer analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
        indexer = new Indexer(analyzer, index);
    }

    private Set<Document> documentsOf(String term) {
        return index.get(term).stream().map(Posting::getDocument).collect(Collectors.toSet());
    }

    private List<Integer> positionsOf(String term, Document document) {
        return index.get(term).stream()
                .filter(p -> p.getDocument().equals(document))
                .findFirst()
                .orElseThrow()
                .getPositions();
    }

    @Test
    void indexesOneDocument() {
        indexer.index(d1);

        assertEquals(Set.of(d1), documentsOf("java"));
        assertEquals(Set.of(d1), documentsOf("engin"));
    }

    @Test
    void indexesAllDocumentsOfTinyCorpus() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertEquals(Set.of(d1, d2), documentsOf("java"));
        assertEquals(Set.of(d1, d3), documentsOf("search"));
        assertEquals(Set.of(d2), documentsOf("index"));
        assertEquals(Set.of(d3), documentsOf("rank"));
        assertEquals(3, index.docCount());
    }

    @Test
    void storesOnePostingPerDocumentAndTerm() {
        Document repeated = new Document(4, "d.txt", "java java java");
        indexer.index(repeated);

        assertEquals(1, index.get("java").size());
    }

    @Test
    void storesThePositionOfEachToken() {
        indexer.index(d1);

        assertEquals(List.of(0), positionsOf("java", d1));
        assertEquals(List.of(1), positionsOf("search", d1));
        assertEquals(List.of(2), positionsOf("engin", d1));
    }

    @Test
    void repeatedTermKeepsAllItsPositionsInOrder() {
        Document doc = new Document(4, "d.txt", "java index java search java");
        indexer.index(doc);

        assertEquals(List.of(0, 2, 4), positionsOf("java", doc));
        assertEquals(3, index.termFrequency("java", doc));
    }

    @Test
    void termIsCountedWhateverItsCase() {
        Document mixed = new Document(5, "e.txt", "Java JAVA java");
        indexer.index(mixed);

        assertEquals(List.of(0, 1, 2), positionsOf("java", mixed));
    }

    @Test
    void unknownTermReturnsEmptyList() {
        indexer.indexAll(List.of(d1, d2, d3));

        assertTrue(index.get("python").isEmpty());
    }

    @Test
    void stopwordsAreNotIndexed() {
        indexer.index(new Document(6, "f.txt", "the java index"));

        assertTrue(index.get("the").isEmpty());
    }

    @Test
    void removedStopwordsKeepOriginalPositions() {
        Document doc = new Document(6, "f.txt", "the java index");
        indexer.index(doc);

        assertEquals(List.of(1), positionsOf("java", doc));
    }
}
