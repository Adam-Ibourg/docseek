package docseek.ui;

import docseek.engine.SearchEngine;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public class FoldersController {

    private final FoldersScreen screen;
    private final SearchEngine engine;
    private final Executor background;   // where indexing runs
    private final Executor ui;           // where the screen may be touched
    private final List<Path> folders = new ArrayList<>();
    private boolean busy;
    private Consumer<List<Path>> onIndexed = indexed -> { };
    private Consumer<List<Path>> onChanged = changed -> { };
    private Consumer<Boolean> onBusy = now -> { };

    public FoldersController(FoldersScreen screen, SearchEngine engine, Executor background, Executor ui) {
        this.screen = screen;
        this.engine = engine;
        this.background = background;
        this.ui = ui;
        screen.onAdd(this::add);
        screen.onRemove(this::remove);
        screen.onIndex(this::index);
    }

    // told on the UI thread after indexing worked, e.g. so the stats page can refresh
    public void onIndexed(Consumer<List<Path>> listener) {
        this.onIndexed = listener;
    }

    // told after a folder was added or removed, so the list can be saved
    public void onFoldersChanged(Consumer<List<Path>> listener) {
        this.onChanged = listener;
    }

    // told true when indexing starts and false when it ends, so search can wait
    public void onBusy(Consumer<Boolean> listener) {
        this.onBusy = listener;
    }

    // the folders saved last time, at start-up
    public void load(List<Path> saved) {
        folders.clear();
        folders.addAll(saved);
        screen.showFolders(List.copyOf(folders));
        refreshCounts(List.copyOf(folders), false);
    }

    public List<Path> folders() {
        return List.copyOf(folders);
    }

    void add(Path folder) {
        Path clean = folder.toAbsolutePath().normalize();
        if (!folders.contains(clean)) {
            folders.add(clean);
            onChanged.accept(List.copyOf(folders));
        }
        screen.showFolders(List.copyOf(folders));
    }

    void remove(Path folder) {
        if (folders.remove(folder)) {
            onChanged.accept(List.copyOf(folders));
        }
        screen.showFolders(List.copyOf(folders));
    }

    public void index() {
        if (busy) {
            return;                                 // Re-index on the stats page while a run is going
        }
        if (folders.isEmpty()) {
            screen.showError("Add a folder first");
            return;
        }
        List<Path> chosen = List.copyOf(folders);   // the list can change while indexing runs
        setBusy(true);
        background.execute(() -> {
            try {
                engine.indexFolders(chosen, (done, total, file) ->
                        ui.execute(() -> screen.showProgress(done, total, file)));
                long documents = engine.stats().documents();
                Map<Path, Long> counts = counts(chosen, true);
                ui.execute(() -> {
                    screen.showCounts(counts);
                    screen.showDone("Indexed " + documents + " documents");
                    onIndexed.accept(chosen);
                });
            } catch (RuntimeException e) {
                ui.execute(() -> screen.showError("Indexing failed: " + e.getMessage()));
            } finally {
                ui.execute(() -> setBusy(false));
            }
        });
    }

    private void setBusy(boolean now) {
        busy = now;
        screen.setBusy(now);
        onBusy.accept(now);
    }

    private void refreshCounts(List<Path> chosen, boolean justIndexed) {
        background.execute(() -> {                  // folderStats walks the whole index
            Map<Path, Long> counts = counts(chosen, justIndexed);
            ui.execute(() -> screen.showCounts(counts));
        });
    }

    // right after a run every folder gets its count, even 0; at start-up 0 means "not indexed"
    private Map<Path, Long> counts(List<Path> chosen, boolean justIndexed) {
        Map<Path, Long> counts = new LinkedHashMap<>();
        engine.folderStats(chosen).forEach((folder, stats) -> {
            if (justIndexed || stats.documents() > 0) {
                counts.put(folder, stats.documents());
            }
        });
        return counts;
    }
}
