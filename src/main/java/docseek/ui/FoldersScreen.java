package docseek.ui;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

// what the folders controller needs from the screen, so tests can use a fake one
interface FoldersScreen {
    void onAdd(Consumer<Path> action);        // the user chose a folder
    void onRemove(Consumer<Path> action);     // the selected folder
    void onIndex(Runnable action);
    void showFolders(List<Path> folders);
    void showCounts(Map<Path, Long> documents);   // a folder without a count is "not indexed"
    void showProgress(int done, int total, Path file);
    void showDone(String text);
    void showError(String text);
    void setBusy(boolean busy);
}
