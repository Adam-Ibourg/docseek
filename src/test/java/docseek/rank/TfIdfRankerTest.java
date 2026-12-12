package docseek.rank;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.*;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TfIdfRankerTest {

    private static final double DELTA = 1e-9;

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");
    private final Document d4 = new Document(4, "d.txt", "java java user interface");

    private Ranker ranker;

    @BeforeEach
    void setUp() {
        InvertedIndex index = new InvertedIndex();
        Analyzer analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
        new Indexer(analyzer, index).indexAll(List.of(d1, d2, d3, d4));
        ranker = new TfIdfRanker(index);
    }

    @Test
    void scoresOneTermWithTfTimesIdf() {
        double idfJava = Math.log10(4.0 / 3);

        assertEquals(1 * idfJava, ranker.score(List.of("java"), d1), DELTA);
        assertEquals(2 * idfJava, ranker.score(List.of("java"), d4), DELTA);
    }

    @Test
    void sumsScoresOverQueryTerms() {
        double idfJava = Math.log10(4.0 / 3);
        double idfSearch = Math.log10(4.0 / 2);

        assertEquals(idfJava + idfSearch, ranker.score(List.of("java", "search"), d1), DELTA);
    }

    @Test
    void rareTermScoresHigherThanCommonTerm() {
        assertTrue(ranker.score(List.of("rank"), d3) > ranker.score(List.of("java"), d1));
    }

    @Test
    void documentWithoutTheTermScoresZero() {
        assertEquals(0.0, ranker.score(List.of("rank"), d1), DELTA);
    }

    @Test
    void unknownTermScoresZero() {
        assertEquals(0.0, ranker.score(List.of("python"), d1), DELTA);
    }

    @Test
    void termInEveryDocumentScoresZero() {
        InvertedIndex index = new InvertedIndex();
        Document a = new Document(1, "a.txt", "java");
        Document b = new Document(2, "b.txt", "java search");
        Analyzer analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
        new Indexer(analyzer, index).indexAll(List.of(a, b));

        assertEquals(0.0, new TfIdfRanker(index).score(List.of("java"), b), DELTA);
    }
}
