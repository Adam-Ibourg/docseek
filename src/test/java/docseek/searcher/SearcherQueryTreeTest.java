package docseek.searcher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.Analyzer;
import docseek.analysis.TestAnalyzers;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QuerySyntaxException;
import docseek.rank.Ranker;
import docseek.rank.TfIdfRanker;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SearcherQueryTreeTest {

    private final Document d1 = new Document(1, "a.txt", "java search engine");
    private final Document d2 = new Document(2, "b.txt", "java python scripts");
    private final Document d3 = new Document(3, "c.txt", "python search tips");
    private final Document d4 = new Document(4, "d.txt", "inverted index in java");
    private final Document d5 = new Document(5, "e.txt", "index of java books");
    private final Document d6 = new Document(6, "f.txt", "cooking recipes");

    private Analyzer analyzer;
    private InvertedIndex index;
    private Searcher searcher;

    @BeforeEach
    void setUp() {
        analyzer = TestAnalyzers.standard();
        index = new InvertedIndex();
        new Indexer(analyzer, index).indexAll(List.of(d1, d2, d3, d4, d5, d6));
        searcher = new Searcher(analyzer, index, new TfIdfRanker(index));
    }

    private static Set<Document> documentsOf(List<Result> results) {
        return results.stream().map(Result::getDocument).collect(Collectors.toSet());
    }

    // a ranker that remembers the terms it was given, and scores every document 1
    private static class RecordingRanker implements Ranker {
        final List<String> terms = new ArrayList<>();

        @Override
        public double score(List<String> queryTerms, Document document) {
            terms.clear();
            terms.addAll(queryTerms);
            return 1;
        }
    }

    // filtering

    @Test
    void andKeepsDocumentsWithBothTerms() {
        assertEquals(Set.of(d1), documentsOf(searcher.search("java AND search")));
    }

    @Test
    void notRemovesDocuments() {
        assertEquals(Set.of(d1, d4, d5), documentsOf(searcher.search("java NOT python")));
    }

    @Test
    void notNeverReturnsADocumentWithTheExcludedWord() {
        for (Result r : searcher.search("java NOT python")) {
            assertFalse(r.getDocument().text().contains("python"));
        }
    }

    @Test
    void notAloneReturnsAllOtherDocuments() {
        assertEquals(Set.of(d3, d6), documentsOf(searcher.search("NOT java")));
    }

    @Test
    void orNotKeepsBothSides() {
        assertEquals(Set.of(d1, d2, d4, d5, d6), documentsOf(searcher.search("java OR NOT python")));
    }

    @Test
    void phraseNeedsWordsNextToEachOther() {
        assertEquals(Set.of(d4), documentsOf(searcher.search("\"inverted index\"")));
    }

    @Test
    void groupsChangeTheResult() {
        assertEquals(Set.of(d1, d3), documentsOf(searcher.search("(java OR python) AND search")));
    }

    @Test
    void onlyMatchingDocumentsAreReturned() {
        Ranker everyoneScores = (terms, document) -> 1;
        Searcher s = new Searcher(analyzer, index, everyoneScores);

        assertEquals(Set.of(d1), documentsOf(s.search("java AND search")));
    }

    // terms given to the ranker

    @Test
    void rankerGetsTheQueryTerms() {
        RecordingRanker ranker = new RecordingRanker();
        new Searcher(analyzer, index, ranker).search("java AND search");

        assertEquals(Set.of("java", "search"), new HashSet<>(ranker.terms));
    }

    @Test
    void rankerNeverGetsNotTerms() {
        RecordingRanker ranker = new RecordingRanker();
        new Searcher(analyzer, index, ranker).search("java NOT python");

        assertEquals(List.of("java"), ranker.terms);
    }

    @Test
    void rankerNeverGetsNotTermsAfterOr() {
        RecordingRanker ranker = new RecordingRanker();
        new Searcher(analyzer, index, ranker).search("java OR NOT python");

        assertEquals(List.of("java"), ranker.terms);
    }

    @Test
    void rankerGetsPhraseTerms() {
        RecordingRanker ranker = new RecordingRanker();
        new Searcher(analyzer, index, ranker).search("\"inverted index\"");

        assertEquals(Set.of("invert", "index"), new HashSet<>(ranker.terms));
    }

    @Test
    void rankerGetsEachTermOnce() {
        RecordingRanker ranker = new RecordingRanker();
        new Searcher(analyzer, index, ranker).search("java OR (java AND search)");

        assertEquals(2, ranker.terms.size());
        assertEquals(Set.of("java", "search"), new HashSet<>(ranker.terms));
    }

    // ordering

    @Test
    void resultsAreSortedByScoreDescending() {
        List<Result> results = searcher.search("java OR search");

        for (int i = 1; i < results.size(); i++) {
            assertTrue(results.get(i - 1).getScore() >= results.get(i).getScore());
        }
    }

    @Test
    void notAloneResultsHaveZeroScore() {
        for (Result r : searcher.search("NOT java")) {
            assertEquals(0.0, r.getScore());
        }
    }

    @Test
    void equalScoresAreSortedByPath() {
        List<Result> results = searcher.search("NOT java");

        assertEquals(List.of(d3, d6), results.stream().map(Result::getDocument).toList());
    }

    // errors

    @Test
    void syntaxErrorReachesTheCaller() {
        assertThrows(QuerySyntaxException.class, () -> searcher.search("java AND"));
    }

    @Test
    void stopwordOnlyQueryReturnsEmptyList() {
        assertTrue(searcher.search("the AND of").isEmpty());
    }
}
