package docseek.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.Analyzer;
import docseek.analysis.TestAnalyzers;
import docseek.index.IndexStats;
import docseek.index.ProgressListener;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QuerySyntaxException;
import docseek.rank.ScoreBreakdown;
import docseek.rank.TfIdfRanker;
import docseek.snippet.Snippet;
import docseek.snippet.Span;
import docseek.snippet.WindowSnippetMaker;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class SearchEngineTest {

    private static final Path NOTES = Path.of("notes");
    private static final Path OTHER = Path.of("other");

    private FakeIndexManager manager;
    private SearchEngine engine;
    private final List<String> progress = new ArrayList<>();
    private final ProgressListener recorder =
            (done, total, file) -> progress.add(done + "/" + total + " " + file.getFileName());

    @BeforeEach
    void setUp() {
        Analyzer analyzer = TestAnalyzers.standard();
        manager = new FakeIndexManager(analyzer);
        manager.putFile(new Document(1, "notes/a.txt", "java search engine"));
        manager.putFile(new Document(2, "notes/b.txt", "java python scripts"));
        manager.putFile(new Document(3, "notes/c.txt", "python search tips"));
        manager.putFile(new Document(4, "notes/sub/d.txt", "inverted index in java"));
        manager.putFile(new Document(5, "other/e.txt", "cooking recipes"));
        engine = new SearchEngine(analyzer, manager, new TfIdfRanker(manager.index()),
                new WindowSnippetMaker(analyzer));
    }

    private void indexNotes() {
        engine.indexFolders(List.of(NOTES), recorder);
    }

    private static List<String> names(List<Result> results) {
        return results.stream().map(r -> r.getDocument().path().getFileName().toString()).toList();
    }

    private static Set<String> nameSet(List<Result> results) {
        return names(results).stream().collect(Collectors.toSet());
    }

    @Nested
    class Search {

        @Test
        void nothingBeforeIndexing() {
            assertTrue(engine.search("java").isEmpty());
        }

        @Test
        void findsIndexedDocuments() {
            indexNotes();
            assertEquals(Set.of("a.txt", "b.txt", "d.txt"), nameSet(engine.search("java")));
        }

        @Test
        void bestMatchFirst() {
            indexNotes();
            assertEquals("a.txt", names(engine.search("java search")).get(0));
        }

        @Test
        void unknownWordGivesNothing() {
            indexNotes();
            assertTrue(engine.search("kotlin").isEmpty());
        }

        @Test
        void fullQuerySyntaxWorks() {
            indexNotes();
            assertEquals(List.of("a.txt"), names(engine.search("\"search engine\"")));
            assertEquals(Set.of("a.txt", "d.txt"), nameSet(engine.search("java NOT python")));
            assertEquals(List.of("b.txt"), names(engine.search("java AND python")));
        }

        @Test
        void blankQueryGivesNothing() {
            indexNotes();
            assertTrue(engine.search("").isEmpty());
            assertTrue(engine.search("   ").isEmpty());
        }

        @Test
        void syntaxErrorReachesTheCaller() {
            indexNotes();
            assertThrows(QuerySyntaxException.class, () -> engine.search("(java"));
        }
    }

    @Nested
    class Indexing {

        @Test
        void listenerCalledOncePerFile() {
            indexNotes();
            assertEquals(4, progress.size());
        }

        @Test
        void listenerCountsUpToTheTotal() {
            indexNotes();
            List<String> counts = progress.stream().map(p -> p.substring(0, p.indexOf(' '))).toList();
            assertEquals(List.of("1/4", "2/4", "3/4", "4/4"), counts);
        }

        @Test
        void listenerGetsEveryFile() {
            indexNotes();
            Set<String> files = progress.stream().map(p -> p.substring(p.indexOf(' ') + 1))
                    .collect(Collectors.toSet());
            assertEquals(Set.of("a.txt", "b.txt", "c.txt", "d.txt"), files);
        }

        @Test
        void onlyChosenFoldersAreIndexed() {
            indexNotes();
            assertTrue(engine.search("cooking").isEmpty());

            engine.indexFolders(List.of(OTHER), recorder);
            assertEquals(List.of("e.txt"), names(engine.search("cooking")));
        }

        @Test
        void severalFoldersAtOnce() {
            engine.indexFolders(List.of(NOTES, OTHER), recorder);
            assertEquals(5, progress.size());
            assertEquals(5, engine.stats().documents());
        }

        @Test
        void indexingTwiceDoesNotDuplicate() {
            indexNotes();
            indexNotes();
            assertEquals(3, engine.search("java").size());
            assertEquals(4, engine.stats().documents());
        }

        @Test
        void changedFileIsSearchedWithItsNewText() {
            indexNotes();
            manager.putFile(new Document(1, "notes/a.txt", "rust compiler"));
            indexNotes();

            assertEquals(Set.of("b.txt", "d.txt"), nameSet(engine.search("java")));
            assertEquals(List.of("a.txt"), names(engine.search("rust")));
        }

        @Test
        void deletedFileIsNotFoundAnyMore() {
            indexNotes();
            manager.deleteFile("notes/b.txt");
            indexNotes();

            assertEquals(List.of("c.txt"), names(engine.search("python")));
            assertEquals(3, engine.stats().documents());
        }
    }

    @Nested
    class Suggest {

        @Test
        void nothingBeforeIndexing() {
            assertTrue(engine.suggest("ja").isEmpty());
        }

        @Test
        void completesWordsFromIndexedFiles() {
            indexNotes();
            assertEquals(List.of("java"), engine.suggest("ja"));
        }

        @Test
        void keepsTheStartOfTheQuery() {
            indexNotes();
            assertEquals(List.of("java AND search"), engine.suggest("java AND sea"));
        }

        @Test
        void wordsFromFoldersNotIndexedAreNotSuggested() {
            indexNotes();
            assertTrue(engine.suggest("cook").isEmpty());
        }

        @Test
        void followsAChangedFile() {
            indexNotes();
            manager.putFile(new Document(1, "notes/a.txt", "rust compiler"));
            indexNotes();

            assertEquals(List.of("rust"), engine.suggest("ru"));
            assertTrue(engine.suggest("eng").isEmpty());
        }

        @Test
        void forgetsADeletedFile() {
            indexNotes();
            manager.deleteFile("notes/b.txt");
            indexNotes();

            assertTrue(engine.suggest("scr").isEmpty());
            assertEquals(List.of("python"), engine.suggest("py"));
        }

        @Test
        void reindexingDoesNotCountWordsTwice() {
            manager.putFile(new Document(6, "other/f.txt", "jar jar jar jar"));   // jar 4, java 3
            engine.indexFolders(List.of(NOTES, OTHER), recorder);
            assertEquals(List.of("jar", "java"), engine.suggest("ja"));

            engine.indexFolders(List.of(NOTES, OTHER), recorder);   // java would become 6 if counted twice
            assertEquals(List.of("jar", "java"), engine.suggest("ja"));
        }
    }

    @Nested
    class Stats {

        @Test
        void emptyBeforeIndexing() {
            IndexStats stats = engine.stats();
            assertEquals(0, stats.documents());
            assertEquals(0, stats.terms());
        }

        @Test
        void countsIndexedDocuments() {
            indexNotes();
            IndexStats stats = engine.stats();
            assertEquals(4, stats.documents());
            assertTrue(stats.terms() > 0);
            assertTrue(stats.averageLength() > 0);
        }
    }

    private Document file(String path) {
        return manager.index().allDocuments().stream()
                .filter(d -> d.path().equals(Path.of(path).toAbsolutePath().normalize()))
                .findFirst().orElseThrow();
    }

    private static Set<String> words(ScoreBreakdown explanation) {
        return explanation.children().stream()
                .map(part -> part.label().split(" = ")[0])          // "java = 0.12" -> "java"
                .collect(Collectors.toSet());
    }

    @Nested
    class Snippets {

        @Test
        void highlightsTheQueryWords() {
            indexNotes();
            Snippet snippet = engine.snippet(file("notes/a.txt"), "java search");
            assertEquals("java search engine", snippet.text());
            assertEquals(List.of(new Span(0, 4), new Span(5, 11)), snippet.highlights());
        }

        @Test
        void highlightsOtherFormsOfTheWord() {
            indexNotes();
            Snippet snippet = engine.snippet(file("notes/b.txt"), "script");
            assertEquals(List.of(new Span(12, 19)), snippet.highlights());     // "scripts"
        }

        @Test
        void highlightsEveryWordOfAPhrase() {
            indexNotes();
            Snippet snippet = engine.snippet(file("notes/a.txt"), "\"search engine\"");
            assertEquals(List.of(new Span(5, 11), new Span(12, 18)), snippet.highlights());
        }

        @Test
        void wordsAfterNotAreNotHighlighted() {
            indexNotes();
            Snippet snippet = engine.snippet(file("notes/b.txt"), "java NOT python");
            assertEquals(List.of(new Span(0, 4)), snippet.highlights());
        }

        @Test
        void blankQueryShowsTheStartWithoutHighlights() {
            indexNotes();
            assertEquals(new Snippet("java search engine", List.of()), engine.snippet(file("notes/a.txt"), "  "));
        }

        @Test
        void syntaxErrorReachesTheCaller() {
            indexNotes();
            assertThrows(QuerySyntaxException.class, () -> engine.snippet(file("notes/a.txt"), "(java"));
        }
    }

    @Nested
    class Explain {

        @Test
        void sameScoreAsTheSearch() {
            indexNotes();
            for (Result r : engine.search("java search")) {
                assertEquals(r.getScore(), engine.explain(r.getDocument(), "java search").value(), 1e-9);
            }
        }

        @Test
        void onePartPerQueryWord() {
            indexNotes();
            assertEquals(Set.of("java", "search"), words(engine.explain(file("notes/a.txt"), "java search")));
        }

        @Test
        void wordsAfterNotAreLeftOut() {
            indexNotes();
            assertEquals(Set.of("java"), words(engine.explain(file("notes/b.txt"), "java NOT python")));
        }

        @Test
        void countsTheDocumentsWithATerm() {
            indexNotes();
            assertEquals(3, engine.documentsWith("java"));   // a.txt, b.txt and sub/d.txt
        }

        @Test
        void givesBackTheWordsAsTyped() {
            String inverted = TestAnalyzers.standard().analyze("inverted").get(0).term();
            Map<String, String> words = engine.typedWords("java AND \"inverted index\" NOT the");
            assertEquals("inverted", words.get(inverted));
            assertEquals("java", words.get("java"));
            assertEquals(3, words.size());                    // AND, NOT and the stop word "the" are left out
        }

        @Test
        void blankQueryExplainsAZeroScore() {
            indexNotes();
            ScoreBreakdown explanation = engine.explain(file("notes/a.txt"), "");
            assertEquals(0, explanation.value());
            assertTrue(explanation.children().isEmpty());
        }
    }

    @Nested
    class FolderStats {

        @Test
        void oneEntryPerFolderInTheGivenOrder() {
            indexNotes();
            Path sub = Path.of("notes/sub");
            Map<Path, IndexStats> stats = engine.folderStats(List.of(sub, NOTES));
            assertEquals(List.of(sub, NOTES), List.copyOf(stats.keySet()));
            assertEquals(1, stats.get(sub).documents());
            assertEquals(4, stats.get(NOTES).documents());              // subfolders included
        }

        @Test
        void folderNotIndexedCountsNothing() {
            indexNotes();
            assertEquals(0, engine.folderStats(List.of(OTHER)).get(OTHER).documents());
        }
    }

    @Nested
    class FileTypes {

        @Test
        void emptyBeforeIndexing() {
            assertTrue(engine.extensionCounts().isEmpty());
        }

        @Test
        void countsDocumentsPerExtension() {
            manager.putFile(new Document(6, "notes/f.md", "markdown notes"));
            indexNotes();
            assertEquals(Map.of("md", 1L, "txt", 4L), engine.extensionCounts());
        }
    }

    @Test
    void suggestsFromAnIndexLoadedBefore() {
        indexNotes();
        SearchEngine reopened = new SearchEngine(TestAnalyzers.standard(), manager,
                new TfIdfRanker(manager.index()), new WindowSnippetMaker(TestAnalyzers.standard()));
        assertTrue(reopened.suggest("pyth").contains("python"));
    }

    @Test
    void removedFolderLeavesTheIndex() {
        engine.indexFolders(List.of(NOTES, OTHER), recorder);
        engine.indexFolders(List.of(NOTES), recorder);
        assertTrue(engine.search("cooking").isEmpty());
        assertEquals(4, engine.stats().documents());
    }

    @Test
    void rankerCanBeSwapped() {
        indexNotes();
        double tfidf = engine.search("python").get(0).getScore();
        engine.useRanker(new docseek.rank.BM25Ranker(manager.index(), 1.2, 0.75));
        assertTrue(tfidf != engine.search("python").get(0).getScore());
    }

    @Test
    void countsChangedFiles() {
        indexNotes();
        manager.putFile(new Document(6, "notes/e.txt", "new file"));
        assertEquals(1, engine.changedFiles(List.of(NOTES)));
    }

    @Test
    void clearEmptiesTheIndex() {
        indexNotes();
        engine.clear();
        assertEquals(0, engine.stats().documents());
        assertTrue(engine.suggest("jav").isEmpty());
    }
}
