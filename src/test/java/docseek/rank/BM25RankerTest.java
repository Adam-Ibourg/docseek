package docseek.rank;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.TestAnalyzers;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BM25RankerTest {

    private static final double DELTA = 1e-9;

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");
    private final Document d4 = new Document(4, "d.txt", "java java user interface");

    private InvertedIndex index;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
        new Indexer(TestAnalyzers.standard(), index).indexAll(List.of(d1, d2, d3, d4));
    }

    private double score(double k1, double b, String term, Document d) {
        return new BM25Ranker(index, k1, b).score(List.of(term), d);
    }

    @Test
    void repeatingATermHelpsLessEachTime() {
        double idfJava = Math.log(10.0 / 7);

        assertEquals(idfJava, score(1.2, 0, "java", d1), DELTA);
        assertEquals(idfJava * 4.4 / 3.2, score(1.2, 0, "java", d4), DELTA);
    }

    @Test
    void sumsScoresOverQueryTerms() {
        Ranker ranker = new BM25Ranker(index, 1.2, 0);

        assertEquals(Math.log(10.0 / 7) + Math.log(2),
                ranker.score(List.of("java", "search"), d1), DELTA);
    }

    @Test
    void missingTermScoresZero() {
        assertEquals(0.0, score(1.2, 0.75, "python", d1), DELTA);
        assertEquals(0.0, score(1.2, 0.75, "rank", d1), DELTA);
    }

    @Test
    void takesDocumentLengthIntoAccount() {
        assertEquals(Math.log(10.0 / 7) * 4.4 / 3.5, score(1.2, 0.75, "java", d4), DELTA);
        assertEquals(Math.log(10.0 / 3) * 2.2 / 1.9, score(1.2, 0.75, "rank", d3), DELTA);
    }

    @Test
    void longerDocumentWithSameFrequencyScoresLower() {
        // "search" appears once in both, d3 is shorter than d1
        assertTrue(score(1.2, 0.75, "search", d3) > score(1.2, 0.75, "search", d1));
    }

    @Test
    void changingTheParametersChangesTheScore() {
        double usual = score(1.2, 0.75, "java", d4);

        assertNotEquals(usual, score(2.0, 0.75, "java", d4), DELTA);
        assertNotEquals(usual, score(1.2, 0.2, "java", d4), DELTA);
    }
}