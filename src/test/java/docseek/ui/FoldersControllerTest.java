package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.Analyzer;
import docseek.analysis.TestAnalyzers;
import docseek.engine.FakeIndexManager;
import docseek.engine.SearchEngine;
import docseek.index.ProgressListener;
import docseek.model.Document;
import docseek.rank.TfIdfRanker;
import docseek.snippet.WindowSnippetMaker;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class FoldersControllerTest {

    // a screen without a window: it remembers what the controller showed
    static class FakeScreen implements FoldersScreen {
        Consumer<Path> add;
        Consumer<Path> remove;
        Runnable index;
        List<Path> folders = List.of();
        List<String> progress = new ArrayList<>();
        List<Boolean> busy = new ArrayList<>();
        String done;
        String error;

        @Override
        public void onAdd(Consumer<Path> action) {
            add = action;
        }

        @Override
        public void onRemove(Consumer<Path> action) {
            remove = action;
        }

        @Override
        public void onIndex(Runnable action) {
            index = action;
        }

        @Override
        public void showFolders(List<Path> folders) {
            this.folders = folders;
        }

        @Override
        public void showProgress(int done, int total, Path file) {
            progress.add(done + "/" + total);
        }

        @Override
        public void showDone(String text) {
            done = text;
        }

        @Override
        public void showError(String text) {
            error = text;
        }

        @Override
        public void setBusy(boolean busy) {
            this.busy.add(busy);
        }
    }

    private final FakeScreen screen = new FakeScreen();
    private final Analyzer analyzer = TestAnalyzers.standard();
    private final Path notes = Path.of("notes").toAbsolutePath().normalize();
    private final Path other = Path.of("other").toAbsolutePath().normalize();

    // both executors run the work straight away, so no threads in the tests
    private FoldersController start(FakeIndexManager manager) {
        SearchEngine engine = new SearchEngine(analyzer, manager,
                new TfIdfRanker(manager.index()), new WindowSnippetMaker(analyzer));
        return new FoldersController(screen, engine, Runnable::run, Runnable::run);
    }

    private FakeIndexManager twoFiles() {
        FakeIndexManager manager = new FakeIndexManager(analyzer);
        manager.putFile(new Document(1, "notes/a.txt", "java search engine"));
        manager.putFile(new Document(2, "notes/b.txt", "python and java scripts"));
        return manager;
    }

    @Test
    void addShowsTheFolder() {
        start(twoFiles());
        screen.add.accept(Path.of("notes"));
        assertEquals(List.of(notes), screen.folders);
    }

    @Test
    void addingTwiceKeepsOne() {
        start(twoFiles());
        screen.add.accept(Path.of("notes"));
        screen.add.accept(Path.of("notes"));
        assertEquals(List.of(notes), screen.folders);
    }

    @Test
    void removeTakesItOut() {
        start(twoFiles());
        screen.add.accept(Path.of("notes"));
        screen.add.accept(Path.of("other"));
        screen.remove.accept(notes);
        assertEquals(List.of(other), screen.folders);
    }

    @Test
    void indexWithoutFoldersAsksForOne() {
        start(twoFiles());
        screen.index.run();
        assertEquals("Add a folder first", screen.error);
        assertTrue(screen.busy.isEmpty());
    }

    @Test
    void indexReportsEveryFile() {
        start(twoFiles());
        screen.add.accept(Path.of("notes"));
        screen.index.run();
        assertEquals(List.of("1/2", "2/2"), screen.progress);
    }

    @Test
    void indexEndsWithTheCount() {
        start(twoFiles());
        screen.add.accept(Path.of("notes"));
        screen.index.run();
        assertEquals("Indexed 2 documents", screen.done);
        assertEquals(List.of(true, false), screen.busy);
    }

    @Test
    void indexTellsTheListener() {
        List<List<Path>> told = new ArrayList<>();
        start(twoFiles()).onIndexed(told::add);
        screen.add.accept(Path.of("notes"));
        screen.index.run();
        assertEquals(List.of(List.of(notes)), told);
    }

    @Test
    void failureShowsAnErrorAndUnlocks() {
        start(new FakeIndexManager(analyzer) {
            @Override
            public void indexFolders(List<Path> folders, ProgressListener listener) {
                throw new IllegalStateException("disk unplugged");
            }
        });
        screen.add.accept(Path.of("notes"));
        screen.index.run();
        assertEquals("Indexing failed: disk unplugged", screen.error);
        assertEquals(List.of(true, false), screen.busy);
    }
}
