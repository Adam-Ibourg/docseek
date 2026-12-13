package docseek.ui;

import docseek.engine.SearchEngine;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QuerySyntaxException;
import docseek.rank.Ranker;
import docseek.rank.ScoreBreakdown;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public class SearchController {

    private final SearchScreen screen;
    private final SearchEngine engine;
    private final Consumer<Path> opener;      // opens a file in its default app
    private final Executor background;        // where the search runs, so the loading icon can turn
    private final Executor ui;                // where the screen may be touched
    private boolean indexing;                 // the index can't be read while it changes
    private int searchNumber;                 // only the newest search may show its results

    static final String INDEXING = "Indexing your folders. Search again when it's done.";
    static final String NOTHING_YET = "Nothing indexed yet. Add a folder on the Folders page.";

    public SearchController(SearchScreen screen, SearchEngine engine, Consumer<Path> opener,
                            Executor background, Executor ui) {
        this.screen = screen;
        this.engine = engine;
        this.opener = opener;
        this.background = background;
        this.ui = ui;
        screen.onSearch(this::search);          // Enter in the box calls search(query)
        screen.onType(text -> screen.showSuggestions(indexing ? List.of() : engine.suggest(text)));
        screen.onOpen(this::open);
        screen.onShowFolder(this::showFolder);
        if (engine.stats().documents() == 0) {
            screen.showNote(NOTHING_YET);
        }
    }

    // told by the folders page when indexing starts and ends
    public void setIndexing(boolean now) {
        indexing = now;
        searchNumber++;                                               // a search still running is too old now
        if (now) {
            screen.showResults(List.of(), doc -> null, doc -> null);   // old results point into the index
            screen.showSuggestions(List.of());
            screen.showNote(INDEXING);
        } else {
            long documents = engine.stats().documents();
            screen.showNote(documents == 0 ? NOTHING_YET
                    : String.format(Locale.US, "Index ready: %,d documents", documents));
        }
    }

    // TF-IDF or BM25 from the Settings page
    public void useRanking(String name, Ranker ranker) {
        engine.useRanker(ranker);
        screen.showRanking(name);
    }

    void search(String query) {
        if (indexing) {
            screen.showNote(INDEXING);
            return;
        }
        int number = ++searchNumber;
        screen.showSearching();
        background.execute(() -> {
            try {
                long start = System.nanoTime();
                List<Result> found = engine.search(query);
                long millis = (System.nanoTime() - start) / 1_000_000;
                Map<String, String> typed = engine.typedWords(query);
                long documents = engine.stats().documents();
                ui.execute(() -> {
                    if (number != searchNumber) {
                        return;                                       // a newer search or indexing came first
                    }
                    screen.showResults(found,
                            doc -> engine.snippet(doc, query),
                            doc -> explain(doc, query, typed, documents));
                    screen.showCount(found.size(), millis);
                });
            } catch (QuerySyntaxException e) {
                ui.execute(() -> {
                    if (number == searchNumber) {
                        screen.showError("Check your query: " + e.getMessage());   // old results stay on screen
                    }
                });
            }
        });
    }

    // one row per word that scored in this file, biggest first
    private Explanation explain(Document doc, String query, Map<String, String> typed, long documents) {
        ScoreBreakdown score = engine.explain(doc, query);
        List<Explanation.Row> rows = new ArrayList<>();
        for (ScoreBreakdown part : score.children()) {
            if (part.value() == 0) {
                continue;                                         // word not in this file
            }
            String term = part.label().split(" = ")[0];          // "invert = 2.67" -> "invert"
            long times = Math.round(part.children().get(0).value());   // first part is tf(term)
            rows.add(new Explanation.Row(typed.getOrDefault(term, term), part.value(),
                    times, engine.documentsWith(term)));
        }
        rows.sort(Comparator.comparingDouble(Explanation.Row::points).reversed());
        return new Explanation(rows, score.value(), documents);
    }

    void open(Document doc) {
        if (exists(doc)) {
            openPath(doc.path(), doc);
        }
    }

    void showFolder(Document doc) {
        if (exists(doc)) {
            openPath(doc.path().getParent(), doc);
        }
    }

    private boolean exists(Document doc) {
        if (!Files.exists(doc.path())) {                // the index can be older than the disk
            screen.showError("This file was moved or deleted. Index the folder again to update the results.");
            return false;
        }
        return true;
    }

    private void openPath(Path path, Document doc) {
        try {
            opener.accept(path);
        } catch (RuntimeException e) {
            screen.showError("Could not open " + doc.path().getFileName());
        }
    }
}
