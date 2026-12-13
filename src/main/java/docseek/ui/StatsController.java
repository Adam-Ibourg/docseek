package docseek.ui;

import docseek.engine.SearchEngine;
import docseek.index.IndexStats;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;

public class StatsController {

    private final StatsScreen screen;
    private final SearchEngine engine;
    private final Executor background;
    private final Executor ui;

    public StatsController(StatsScreen screen, SearchEngine engine, Executor background, Executor ui) {
        this.screen = screen;
        this.engine = engine;
        this.background = background;
        this.ui = ui;
    }

    public void refresh(List<Path> folders) {
        List<Path> chosen = List.copyOf(folders);
        background.execute(() -> {                     // folderStats walks the whole index
            IndexStats all = engine.stats();
            if (all.documents() == 0) {
                ui.execute(screen::showEmpty);
                return;
            }
            List<FolderRow> rows = new ArrayList<>();
            engine.folderStats(chosen).forEach((folder, s) ->
                    rows.add(new FolderRow(name(folder), s.documents(), s.terms(), s.averageLength())));
            List<TypeRow> types = engine.extensionCounts().entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue().reversed())   // biggest bar first
                    .map(e -> new TypeRow("." + e.getKey(), e.getValue()))
                    .toList();
            ui.execute(() -> {
                screen.show(all);
                screen.showFolders(rows, all);
                screen.showFileTypes(types);
            });
        });
    }

    static String name(Path folder) {
        Path last = folder.getFileName();
        return last == null ? folder.toString() : last.toString();   // C:\ has no file name
    }
}
