package docseek.ui;

import docseek.engine.SearchEngine;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public class FoldersController {

    private final FoldersScreen screen;
    private final SearchEngine engine;
    private final Executor background;   // where indexing runs
    private final Executor ui;           // where the screen may be touched
    private final List<Path> folders = new ArrayList<>();
    private Consumer<List<Path>> onIndexed = indexed -> { };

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

    void add(Path folder) {
        Path clean = folder.toAbsolutePath().normalize();
        if (!folders.contains(clean)) {
            folders.add(clean);
        }
        screen.showFolders(List.copyOf(folders));
    }

    void remove(Path folder) {
        folders.remove(folder);
        screen.showFolders(List.copyOf(folders));
    }

    void index() {
        if (folders.isEmpty()) {
            screen.showError("Add a folder first");
            return;
        }
        List<Path> chosen = List.copyOf(folders);   // the list can change while indexing runs
        screen.setBusy(true);
        background.execute(() -> {
            try {
                engine.indexFolders(chosen, (done, total, file) ->
                        ui.execute(() -> screen.showProgress(done, total, file)));
                long documents = engine.stats().documents();
                ui.execute(() -> screen.showDone("Indexed " + documents + " documents"));
                ui.execute(() -> onIndexed.accept(chosen));
            } catch (RuntimeException e) {
                ui.execute(() -> screen.showError("Indexing failed: " + e.getMessage()));
            } finally {
                ui.execute(() -> screen.setBusy(false));
            }
        });
    }
}
