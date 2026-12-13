package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.Analyzer;
import docseek.analysis.TestAnalyzers;
import docseek.engine.FakeIndexManager;
import docseek.engine.SearchEngine;
import docseek.model.Document;
import docseek.model.Result;
import docseek.rank.BM25Ranker;
import docseek.rank.TfIdfRanker;
import docseek.snippet.Snippet;
import docseek.snippet.Span;
import docseek.snippet.WindowSnippetMaker;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SearchControllerTest {

    // a screen without a window: it remembers what the controller showed
    static class FakeScreen implements SearchScreen {
        Consumer<String> action;
        Consumer<String> typing;
        List<String> suggestions;
        List<Result> results;
        Function<Document, Snippet> snippetOf;
        Function<Document, Explanation> explainOf;
        Consumer<Document> open;
        Consumer<Document> showFolder;
        Integer count;
        long millis = -1;
        String error;
        String note;
        String ranking;
        List<String> calls = new ArrayList<>();

        void pressEnter(String query) {
            action.accept(query);
        }

        void type(String text) {
            typing.accept(text);
        }

        @Override
        public void onType(Consumer<String> action) {
            this.typing = action;
        }

        @Override
        public void showSuggestions(List<String> suggestions) {
            this.suggestions = suggestions;
        }

        @Override
        public void onOpen(Consumer<Document> action) {
            this.open = action;
        }

        @Override
        public void onShowFolder(Consumer<Document> action) {
            this.showFolder = action;
        }

        @Override
        public void onSearch(Consumer<String> action) {
            this.action = action;
        }

        @Override
        public void showResults(List<Result> found, Function<Document, Snippet> snippetOf,
                                Function<Document, Explanation> explainOf) {
            this.results = found;
            calls.add("results");
            this.snippetOf = snippetOf;
            this.explainOf = explainOf;
        }

        @Override
        public void showCount(int found, long millis) {
            this.count = found;
            this.millis = millis;
            error = null;
        }

        @Override
        public void showRanking(String name) {
            ranking = name;
        }

        @Override
        public void showSearching() {
            calls.add("searching");
        }

        @Override
        public void showNote(String text) {
            note = text;
        }

        @Override
        public void showError(String text) {
            error = text;
            count = null;
        }
    }

    private final FakeScreen screen = new FakeScreen();
    private final List<Path> opened = new ArrayList<>();
    private final Document a = new Document(1, "notes/a.txt", "java search engine");
    private final Document b = new Document(2, "notes/b.txt", "python and java scripts");
    private FakeIndexManager manager;
    private SearchEngine engine;
    private SearchController controller;

    @BeforeEach
    void setUp() {
        Analyzer analyzer = TestAnalyzers.standard();
        manager = new FakeIndexManager(analyzer);
        manager.putFile(a);
        manager.putFile(b);
        engine = new SearchEngine(analyzer, manager,
                new TfIdfRanker(manager.index()), new WindowSnippetMaker(analyzer));
        engine.indexFolders(List.of(Path.of("notes")), (done, total, file) -> { });
        controller = new SearchController(screen, engine, opened::add,   // remembers instead of opening
                Runnable::run, Runnable::run);
    }

    @Test
    void enterShowsTheResults() {
        screen.pressEnter("search");
        assertEquals(List.of(a), screen.results.stream().map(Result::getDocument).toList());
    }

    @Test
    void countsTheResults() {
        screen.pressEnter("java");
        assertEquals(2, screen.count);
        screen.pressEnter("python");
        assertEquals(1, screen.count);
    }

    @Test
    void measuresTheSearchTime() {
        screen.pressEnter("java");
        assertTrue(screen.millis >= 0);
    }

    @Test
    void noMatchSaysSo() {
        screen.pressEnter("cooking");
        assertEquals(0, screen.count);
    }

    @Test
    void snippetsHighlightTheQuery() {
        screen.pressEnter("java");
        assertEquals(List.of(new Span(0, 4)), screen.snippetOf.apply(a).highlights());
    }

    @Test
    void explainGivesTheSameScore() {
        screen.pressEnter("java search");
        Result first = screen.results.get(0);
        assertEquals(first.getScore(), screen.explainOf.apply(first.getDocument()).total(), 1e-9);
    }

    @Test
    void explainCountsTheWordAndTheDocuments() {
        screen.pressEnter("java search");
        Explanation explanation = screen.explainOf.apply(a);
        Explanation.Row search = explanation.rows().get(0);
        assertEquals("search", search.word());
        assertEquals(1, search.timesHere());
        assertEquals(1, search.documentsWith());
        assertEquals(2, explanation.documents());
        assertEquals(1, explanation.rows().size());         // java is in every document: 0 points, no row
    }

    @Test
    void showFolderOpensTheParent(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("notes.txt"), "java");
        screen.showFolder.accept(new Document(9, file.toString(), "java"));
        assertEquals(List.of(folder), opened);
    }

    @Test
    void syntaxErrorKeepsTheOldResults() {
        screen.pressEnter("java");
        List<Result> before = screen.results;
        screen.pressEnter("(java");
        assertTrue(screen.error.startsWith("Check your query"));
        assertSame(before, screen.results);
    }

    @Test
    void typingShowsSuggestions() {
        screen.type("ja");
        assertEquals(List.of("java"), screen.suggestions);
    }

    @Test
    void suggestionsKeepTheStartOfTheQuery() {
        screen.type("python AND sea");
        assertEquals(List.of("python AND search"), screen.suggestions);
    }

    @Test
    void noSuggestionsAfterASpace() {
        screen.type("java ");
        assertTrue(screen.suggestions.isEmpty());
    }

    @Test
    void goodSearchClearsTheError() {
        screen.pressEnter("(java");
        screen.pressEnter("java");
        assertNull(screen.error);
        assertEquals(2, screen.count);
    }

    @Test
    void openCallsTheOpener(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("notes.txt"), "java");
        screen.open.accept(new Document(9, file.toString(), "java"));
        assertEquals(List.of(file), opened);
    }

    @Test
    void missingFileShowsError() {
        screen.open.accept(a);                       // notes/a.txt is not on disk
        assertTrue(opened.isEmpty());
        assertTrue(screen.error.startsWith("This file was moved or deleted"));
    }

    @Test
    void openerFailureShowsError(@TempDir Path folder) throws IOException {
        Path file = Files.writeString(folder.resolve("notes.txt"), "java");
        FakeScreen other = new FakeScreen();
        Analyzer analyzer = TestAnalyzers.standard();
        FakeIndexManager manager = new FakeIndexManager(analyzer);
        new SearchController(other, new SearchEngine(analyzer, manager,
                new TfIdfRanker(manager.index()), new WindowSnippetMaker(analyzer)),
                path -> {
                    throw new IllegalStateException("no app for .txt");
                }, Runnable::run, Runnable::run);
        other.open.accept(new Document(9, file.toString(), "java"));
        assertEquals("Could not open notes.txt", other.error);
    }

    @Test
    void indexingClearsTheResults() {
        screen.pressEnter("java");
        controller.setIndexing(true);
        assertEquals(List.of(), screen.results);
        assertEquals(SearchController.INDEXING, screen.note);
    }

    @Test
    void noSearchWhileIndexing() {
        controller.setIndexing(true);
        screen.pressEnter("java");
        assertEquals(List.of(), screen.results);
        assertNull(screen.count);
    }

    @Test
    void noSuggestionsWhileIndexing() {
        controller.setIndexing(true);
        screen.type("ja");
        assertEquals(List.of(), screen.suggestions);
    }

    @Test
    void searchWorksAgainAfterIndexing() {
        controller.setIndexing(true);
        controller.setIndexing(false);
        assertEquals("Index ready: 2 documents", screen.note);
        screen.pressEnter("java");
        assertEquals(2, screen.count);
    }

    @Test
    void emptyIndexSaysToAddAFolder() {
        Analyzer analyzer = TestAnalyzers.standard();
        FakeIndexManager empty = new FakeIndexManager(analyzer);
        FakeScreen fresh = new FakeScreen();
        new SearchController(fresh, new SearchEngine(analyzer, empty,
                new TfIdfRanker(empty.index()), new WindowSnippetMaker(analyzer)), opened::add,
                Runnable::run, Runnable::run);
        assertEquals(SearchController.NOTHING_YET, fresh.note);
    }

    @Test
    void rankingCanChange() {
        screen.pressEnter("search");
        double tfidf = screen.results.get(0).getScore();
        controller.useRanking("BM25", new BM25Ranker(manager.index(), 1.2, 0.75));
        screen.pressEnter("search");
        assertEquals("BM25", screen.ranking);
        assertNotEquals(tfidf, screen.results.get(0).getScore());
    }

    // a controller whose searches wait in a list until the test runs them
    private SearchController waiting(List<Runnable> queue, FakeScreen on) {
        return new SearchController(on, engine, opened::add, queue::add, Runnable::run);
    }

    @Test
    void loadingShowsBeforeTheResults() {
        screen.pressEnter("java");
        assertEquals(List.of("searching", "results"), screen.calls);
    }

    @Test
    void resultsAfterIndexingStartedAreDropped() {
        List<Runnable> queue = new ArrayList<>();
        FakeScreen fresh = new FakeScreen();
        SearchController slow = waiting(queue, fresh);
        fresh.pressEnter("java");
        slow.setIndexing(true);
        queue.forEach(Runnable::run);                 // the search ends after indexing began
        assertEquals(List.of(), fresh.results);
    }

    @Test
    void onlyTheNewestSearchShows() {
        List<Runnable> queue = new ArrayList<>();
        FakeScreen fresh = new FakeScreen();
        waiting(queue, fresh);
        fresh.pressEnter("python");
        fresh.pressEnter("search");
        queue.forEach(Runnable::run);
        assertEquals(List.of(a), fresh.results.stream().map(Result::getDocument).toList());
        assertEquals(1, fresh.calls.stream().filter("results"::equals).count());
    }
}
