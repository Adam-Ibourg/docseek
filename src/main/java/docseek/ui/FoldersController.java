package docseek.ui;

import docseek.engine.SearchEngine;
import docseek.index.ProgressListener;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class FoldersController {

    private static final DateTimeFormatter HOUR = DateTimeFormatter.ofPattern("HH:mm");

    private final FoldersScreen screen;
    private final SearchEngine engine;
    private final Executor background;   // where indexing runs
    private final Executor ui;           // where the screen may be touched
    private final List<Path> folders = new ArrayList<>();
    private boolean busy;
    private Supplier<LocalTime> clock = LocalTime::now;
    private Consumer<List<Path>> onIndexed = indexed -> { };
    private Consumer<List<Path>> onChanged = changed -> { };
    private Consumer<Boolean> onBusy = now -> { };
    private ProgressListener onProgress = (done, total, file) -> { };
    private Consumer<String> onError = text -> { };
    private Runnable onCleared = () -> { };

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

    // each file read, on the UI thread, so the stats page can show the progress too
    public void onProgress(ProgressListener listener) {
        this.onProgress = listener;
    }

    // every error, so a button on another page doesn't fail silently
    public void onError(Consumer<String> listener) {
        this.onError = listener;
    }

    // told after Clear index emptied everything
    public void onCleared(Runnable listener) {
        this.onCleared = listener;
    }

    void useClock(Supplier<LocalTime> clock) {        // tests pick the time
        this.clock = clock;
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
            return;                                 // both Index buttons are greyed out meanwhile
        }
        if (folders.isEmpty() && engine.stats().documents() == 0) {
            error("Add a folder first");
            return;
        }
        List<Path> chosen = List.copyOf(folders);   // the list can change while indexing runs
        setBusy(true);
        background.execute(() -> {
            try {
                int changed = engine.changedFiles(chosen);   // before the run, so we can say what it did
                engine.indexFolders(chosen, (done, total, file) -> ui.execute(() -> {
                    screen.showProgress(done, total, file);
                    onProgress.onProgress(done, total, file);
                }));
                long documents = engine.stats().documents();
                Map<Path, Long> counts = counts(chosen, true);
                String text = summary(chosen, changed, documents);
                ui.execute(() -> {
                    screen.showCounts(counts);
                    screen.showDone(text);
                    onIndexed.accept(chosen);
                });
            } catch (RuntimeException e) {
                ui.execute(() -> error("Indexing failed: " + e.getMessage()));
            } finally {
                ui.execute(() -> setBusy(false));
            }
        });
    }

    // "Up to date at 14:05: ...", so a run that had nothing to do still says it ran
    private String summary(List<Path> chosen, int changed, long documents) {
        String at = clock.get().format(HOUR);
        if (chosen.isEmpty()) {
            return "Done at " + at + ": no folders left, the index is empty";
        }
        String docs = String.format(Locale.US, "%,d %s", documents, documents == 1 ? "document" : "documents");
        if (changed == 0) {
            return "Up to date at " + at + ": " + docs + ", no files changed";
        }
        return "Indexed at " + at + ": " + changed + (changed == 1 ? " new or changed file, " : " new or changed files, ")
                + docs;
    }

    // Clear index on the Settings page: the index, the folders and (through onCleared) the run history
    public void clearAll() {
        if (busy) {
            error("Wait for indexing to finish, then clear the index");
            return;
        }
        setBusy(true);
        background.execute(() -> {
            try {
                engine.clear();
                ui.execute(() -> {
                    folders.clear();
                    screen.showFolders(List.of());
                    screen.showCounts(Map.of());
                    onChanged.accept(List.of());
                    screen.showDone("Index cleared");
                    onCleared.run();
                });
            } catch (RuntimeException e) {
                ui.execute(() -> error("Clearing failed: " + e.getMessage()));
            } finally {
                ui.execute(() -> setBusy(false));
            }
        });
    }

    private void error(String text) {
        screen.showError(text);
        onError.accept(text);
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
