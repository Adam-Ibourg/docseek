package docseek.rank;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class TfIdfExplainTest {

    private static final double DELTA = 1e-9;

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");
    private final Document d4 = new Document(4, "d.txt", "java java user interface");

    private Ranker ranker;

    @BeforeEach
    void setUp() {
        InvertedIndex index = new InvertedIndex();
        new Indexer(TestAnalyzers.standard(), index).indexAll(List.of(d1, d2, d3, d4));
        ranker = new TfIdfRanker(index);
    }

    @Test
    void totalMatchesTheScore() {
        List<String> terms = List.of("java", "search");

        assertEquals(ranker.score(terms, d1), ranker.explain(terms, d1).value(), DELTA);
    }

    @Test
    void childrenAddUpToTheTotal() {
        ScoreBreakdown total = ranker.explain(List.of("java", "search"), d1);

        assertEquals(2, total.children().size());
        assertEquals(total.value(),
                total.children().stream().mapToDouble(ScoreBreakdown::value).sum(), DELTA);
    }

    @Test
    void missingTermGivesAZeroNode() {
        ScoreBreakdown node = ranker.explain(List.of("python"), d1).children().get(0);

        assertEquals(0.0, node.value(), DELTA);
        assertTrue(node.children().isEmpty());
    }

    @Test
    void labelsAreReadable() {
        ScoreBreakdown term = ranker.explain(List.of("java"), d1).children().get(0);

        assertEquals(List.of("tf(java) = 1.00", "idf(java) = 0.12"),
                term.children().stream().map(ScoreBreakdown::label).toList());
    }
}