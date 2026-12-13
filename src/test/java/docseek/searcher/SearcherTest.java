package docseek.searcher;

import static org.junit.jupiter.api.Assertions.*;
import docseek.analysis.*;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QuerySyntaxException;
import docseek.rank.Ranker;
import docseek.rank.TfIdfRanker;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearcherTest {

    private final Document d1 = new Document(1, "a.txt", "Java search engine");
    private final Document d2 = new Document(2, "b.txt", "Java inverted index");
    private final Document d3 = new Document(3, "c.txt", "ranking and search");
    private final Document d4 = new Document(4, "d.txt", "user interface");

    private Searcher searcher;

    @BeforeEach
    void setUp() {
        Analyzer analyzer = TestAnalyzers.standard();
        InvertedIndex index = new InvertedIndex();
        new Indexer(analyzer, index).indexAll(List.of(d1, d2, d3, d4));
        searcher = new Searcher(analyzer, index, new TfIdfRanker(index));
    }

    private Set<Document> documentsOf(List<Result> results) {
        return results.stream().map(Result::getDocument).collect(Collectors.toSet());
    }

    @Test
    void findsDocumentsForOneTerm() {
        assertEquals(Set.of(d1, d2), documentsOf(searcher.search("java")));
        assertEquals(Set.of(d3), documentsOf(searcher.search("ranking")));
    }

    @Test
    void queryIsCaseInsensitive() {
        assertEquals(Set.of(d1, d3), documentsOf(searcher.search("SEARCH")));
    }

    @Test
    void spaceBetweenTermsMeansOr() {
        assertEquals(Set.of(d1, d2, d3), documentsOf(searcher.search("java ranking")));
    }

    @Test
    void documentMatchingSeveralTermsAppearsOnce() {
        assertEquals(1, searcher.search("java search").stream()
                .filter(r -> r.getDocument().equals(d1))
                .count());
    }

    @Test
    void unknownTermsAreIgnoredInOrQuery() {
        assertEquals(Set.of(d1, d2), documentsOf(searcher.search("java python")));
    }

    @Test
    void documentMatchingMoreTermsComesFirst() {
        List<Result> results = searcher.search("java search");

        assertEquals(d1, results.get(0).getDocument());
    }

    @Test
    void resultsAreSortedByScoreDescending() {
        List<Result> results = searcher.search("java search index");

        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).getScore() >= results.get(i).getScore());
        }
    }

    @Test
    void matchingDocumentsHavePositiveScore() {
        for (Result r : searcher.search("java search")) {
            assertTrue(r.getScore() > 0);
        }
    }

    @Test
    void unknownTermReturnsEmptyList() {
        assertTrue(searcher.search("python").isEmpty());
    }

    @Test
    void blankQueryReturnsEmptyList() {
        assertTrue(searcher.search("").isEmpty());
        assertTrue(searcher.search("   ").isEmpty());
    }

    @Test
    void punctuationOnlyQueryReturnsEmptyList() {
        assertTrue(searcher.search("!!?").isEmpty());
    }

    @Test
    void usesTheRankerToOrderResults() {
        Analyzer analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
        InvertedIndex index = new InvertedIndex();
        new Indexer(analyzer, index).indexAll(List.of(d1, d2, d3, d4));
        Ranker byId = (terms, document) -> document.id();
        Searcher fakeRanked = new Searcher(analyzer, index, byId);

        List<Result> results = fakeRanked.search("java");

        assertEquals(List.of(d2, d1), results.stream().map(Result::getDocument).toList());
    }

    @Test
    void queryMatchesAnotherFormOfTheWord() {
        Document doc = new Document(5, "e.txt", "running");
        InvertedIndex index = new InvertedIndex();
        Analyzer analyzer = TestAnalyzers.standard();
        new Indexer(analyzer, index).index(doc);
        Searcher s = new Searcher(analyzer, index, new TfIdfRanker(index));

        assertEquals(Set.of(doc), documentsOf(s.search("runs")));
    }

    @Test
    void stopwordOnlyQueryReturnsEmptyList() {
        assertTrue(searcher.search("the").isEmpty());
        assertTrue(searcher.search("and").isEmpty());
    }

    @Test
    void queryTermsAreAnalyzed() {
        assertEquals(Set.of("java", "search"), Set.copyOf(searcher.queryTerms("Java Searching")));
    }

    @Test
    void queryTermsLeaveOutWordsAfterNot() {
        assertEquals(List.of("java"), searcher.queryTerms("java NOT ranking"));
    }

    @Test
    void queryTermsIncludeEveryWordOfAPhrase() {
        assertEquals(Set.of("invert", "index"), Set.copyOf(searcher.queryTerms("\"inverted index\"")));
    }

    @Test
    void blankOrStopwordQueryHasNoTerms() {
        assertTrue(searcher.queryTerms("   ").isEmpty());
        assertTrue(searcher.queryTerms("the").isEmpty());
    }

    @Test
    void queryTermsRejectBadSyntax() {
        assertThrows(QuerySyntaxException.class, () -> searcher.queryTerms("(java"));
    }
}
