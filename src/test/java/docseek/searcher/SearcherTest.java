package docseek.searcher;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.SimpleTokenizer;
import docseek.analysis.Tokenizer;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearcherTest {

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");

    private Searcher searcher;

    @BeforeEach
    void setUp() {
        Tokenizer tokenizer = new SimpleTokenizer();
        InvertedIndex index = new InvertedIndex();
        new Indexer(tokenizer, index).indexAll(List.of(d1, d2, d3));
        searcher = new Searcher(tokenizer, index);
    }

    @Test
    void findsDocumentsForOneWord() {
        assertEquals(Set.of(d1, d2), searcher.search("java"));
        assertEquals(Set.of(d3), searcher.search("ranking"));
    }

    @Test
    void queryIsCaseInsensitive() {
        assertEquals(Set.of(d1, d3), searcher.search("SEARCH"));
    }

    @Test
    void unknownWordReturnsEmptySet() {
        assertTrue(searcher.search("python").isEmpty());
    }

    @Test
    void blankQueryReturnsEmptySet() {
        assertTrue(searcher.search("").isEmpty());
        assertTrue(searcher.search("   ").isEmpty());
    }

    @Test
    void punctuationOnlyQueryReturnsEmptySet() {
        assertTrue(searcher.search("!!?").isEmpty());
    }
}
