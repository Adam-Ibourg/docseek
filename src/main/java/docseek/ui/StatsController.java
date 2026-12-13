package docseek.ui;

import docseek.engine.SearchEngine;
import docseek.index.IndexStats;
import docseek.storage.RunRow;
import java.nio.file.Path;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public class StatsController {

    static final int RUNS_SHOWN = 10;

    private final StatsScreen screen;
    private final SearchEngine engine;
    private final Supplier<List<RunRow>> runs;   // the last runs, oldest first
    private final Executor background;
    private final Executor ui;
    private LongSupplier clock = System::currentTimeMillis;
    private Consumer<String> onFooter = text -> { };
    private long documents;
    private RunRow lastRun;

    public StatsController(StatsScreen screen, SearchEngine engine, Supplier<List<RunRow>> runs,
                           Executor background, Executor ui) {
        this.screen = screen;
        this.engine = engine;
        this.runs = runs;
        this.background = background;
        this.ui = ui;
    }

    // the two lines at the bottom of the rail
    public void onFooter(Consumer<String> listener) {
        this.onFooter = listener;
    }

    void useClock(LongSupplier clock) {           // tests pick the time
        this.clock = clock;
    }

    public void refresh(List<Path> folders) {
        List<Path> chosen = List.copyOf(folders);
        background.execute(() -> {                     // folderStats walks the whole index
            IndexStats all = engine.stats();
            List<RunRow> history = runs.get();
            RunRow last = history.isEmpty() ? null : history.get(history.size() - 1);
            if (all.documents() == 0) {
                ui.execute(() -> {
                    screen.showEmpty();
                    remember(0, last);
                });
                return;
            }
            List<FolderRow> rows = new ArrayList<>();
            engine.folderStats(chosen).forEach((folder, s) ->
                    rows.add(new FolderRow(name(folder), s.documents(), s.terms(), s.averageLength())));
            List<TypeRow> types = engine.extensionCounts().entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())   // biggest bar first
                    .map(e -> new TypeRow("." + e.getKey(), e.getValue()))
                    .toList();
            int changed = engine.changedFiles(chosen);
            ZoneId zone = ZoneId.systemDefault();
            List<RunPoint> points = RunHistory.points(history, zone);
            String range = RunHistory.range(history, zone);
            ui.execute(() -> {
                screen.show(all);
                screen.showFolders(rows, all);
                screen.showFileTypes(types);
                screen.showRuns(points, range);
                screen.showChanged(changed);
                remember(all.documents(), last);
            });
        });
    }

    private void remember(long documents, RunRow last) {
        this.documents = documents;
        this.lastRun = last;
        updateFooter();
    }

    // called every half minute too, so "2 minutes ago" stays true
    public void updateFooter() {
        if (lastRun == null || documents == 0) {
            onFooter.accept("No documents yet\nAdd a folder to start");
            return;
        }
        onFooter.accept(String.format(Locale.US, "%,d documents ready\n", documents)
                + RunHistory.updated(lastRun.at(), clock.getAsLong(), ZoneId.systemDefault()));
    }

    static String name(Path folder) {
        Path last = folder.getFileName();
        return last == null ? folder.toString() : last.toString();   // C:\ has no file name
    }
}
