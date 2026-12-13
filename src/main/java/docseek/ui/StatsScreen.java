package docseek.ui;

import docseek.index.IndexStats;
import java.util.List;

// what the stats controller needs from the screen, so tests can use a fake one
interface StatsScreen {
    void show(IndexStats totals);
    void showFolders(List<FolderRow> rows, IndexStats all);
    void showFileTypes(List<TypeRow> rows);
    void showRuns(List<RunPoint> runs, String range);
    void showChanged(int files);               // "3 files changed since the last index"
    void showEmpty();
}
