package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.Analyzer;
import docseek.analysis.TestAnalyzers;
import docseek.engine.FakeIndexManager;
import docseek.engine.SearchEngine;
import docseek.index.IndexStats;
import docseek.model.Document;
import docseek.rank.TfIdfRanker;
import docseek.snippet.WindowSnippetMaker;
import docseek.storage.RunRow;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StatsControllerTest {

    // a screen without a window: it remembers what the controller showed
    static class FakeScreen implements StatsScreen {
        IndexStats totals;
        List<FolderRow> folders;
        List<TypeRow> types;
        boolean empty;
        List<RunPoint> runs;
        String range;
        Integer changed;

        @Override
        public void show(IndexStats totals) {
            this.totals = totals;
        }

        @Override
        public void showFolders(List<FolderRow> rows, IndexStats all) {
            folders = rows;
        }

        @Override
        public void showFileTypes(List<TypeRow> rows) {
            types = rows;
        }

        @Override
        public void showRuns(List<RunPoint> runs, String range) {
            this.runs = runs;
            this.range = range;
        }

        @Override
        public void showChanged(int files) {
            changed = files;
        }

        @Override
        public void showEmpty() {
            empty = true;
        }
    }

    private final FakeScreen screen = new FakeScreen();
    private final Analyzer analyzer = TestAnalyzers.standard();
    private final FakeIndexManager manager = new FakeIndexManager(analyzer);
    private final SearchEngine engine = new SearchEngine(analyzer, manager,
            new TfIdfRanker(manager.index()), new WindowSnippetMaker(analyzer));
    private final List<RunRow> history = new ArrayList<>();
    private final StatsController controller =
            new StatsController(screen, engine, () -> history, Runnable::run, Runnable::run);
    private final List<Path> folders = List.of(Path.of("notes"), Path.of("code"));

    private void indexThreeFiles() {
        manager.putFile(new Document(1, "notes/a.txt", "java search engine"));
        manager.putFile(new Document(2, "notes/b.txt", "python and java scripts"));
        manager.putFile(new Document(3, "code/C.java", "class searcher"));
        engine.indexFolders(folders, (done, total, file) -> { });
    }

    @Test
    void emptyIndexShowsEmpty() {
        controller.refresh(folders);
        assertTrue(screen.empty);
        assertNull(screen.totals);
    }

    @Test
    void totalsComeFromTheEngine() {
        indexThreeFiles();
        controller.refresh(folders);
        assertEquals(engine.stats(), screen.totals);
    }

    @Test
    void oneRowPerFolderWithItsShortName() {
        indexThreeFiles();
        controller.refresh(folders);
        assertEquals(List.of("notes", "code"), screen.folders.stream().map(FolderRow::folder).toList());
        assertEquals(List.of(2L, 1L), screen.folders.stream().map(FolderRow::documents).toList());
    }

    @Test
    void fileTypesMostFirstWithADot() {
        indexThreeFiles();
        controller.refresh(folders);
        assertEquals(List.of(new TypeRow(".txt", 2), new TypeRow(".java", 1)), screen.types);
    }

    @Test
    void driveRootKeepsItsFullName() {
        Path root = Path.of("notes").toAbsolutePath().getRoot();
        assertEquals(root.toString(), StatsController.name(root));
    }

    @Test
    void oneBarPerSavedRun() {
        indexThreeFiles();
        history.add(new RunRow(0, 2, folders));
        history.add(new RunRow(86_400_000, 3, folders));
        controller.refresh(folders);
        assertEquals(List.of(2L, 3L), screen.runs.stream().map(RunPoint::documents).toList());
    }

    @Test
    void countsTheChangedFiles() {
        indexThreeFiles();
        manager.putFile(new Document(4, "notes/new.txt", "fresh notes"));
        manager.deleteFile("code/C.java");
        controller.refresh(folders);
        assertEquals(2, screen.changed);
    }

    @Test
    void footerSaysHowManyAndWhen() {
        List<String> footer = new ArrayList<>();
        controller.onFooter(footer::add);
        controller.useClock(() -> 5 * 60_000);
        indexThreeFiles();
        history.add(new RunRow(0, 3, folders));
        controller.refresh(folders);
        assertEquals("3 documents ready\nUpdated 5 minutes ago", footer.get(footer.size() - 1));
    }

    @Test
    void footerBeforeTheFirstRun() {
        List<String> footer = new ArrayList<>();
        controller.onFooter(footer::add);
        controller.refresh(folders);
        assertEquals("No documents yet\nAdd a folder to start", footer.get(0));
    }
}
