package docseek.ui;

import docseek.engine.SearchEngine;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QuerySyntaxException;
import docseek.rank.ScoreBreakdown;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class SearchController {

    private final SearchScreen screen;
    private final SearchEngine engine;
    private final Consumer<Path> opener;      // opens a file in its default app

    public SearchController(SearchScreen screen, SearchEngine engine, Consumer<Path> opener) {
        this.screen = screen;
        this.engine = engine;
        this.opener = opener;
        screen.onSearch(this::search);          // Enter in the box calls search(query)
        screen.onType(text -> screen.showSuggestions(engine.suggest(text)));
        screen.onOpen(this::open);
        screen.onShowFolder(this::showFolder);
    }

    void search(String query) {
        try {
            long start = System.nanoTime();
            List<Result> found = engine.search(query);
            long millis = (System.nanoTime() - start) / 1_000_000;
            Map<String, String> typed = engine.typedWords(query);
            long documents = engine.stats().documents();
            screen.showResults(found,
                    doc -> engine.snippet(doc, query),
                    doc -> explain(doc, query, typed, documents));
            screen.showCount(found.size(), millis);
        } catch (QuerySyntaxException e) {
            screen.showError("Check your query: " + e.getMessage());   // old results stay on screen
        }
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
