package docseek.index;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.crawl.Crawler;
import docseek.crawl.extract.ExtractorFactory;
import docseek.crawl.extract.TextExtractor;
import docseek.storage.Database;
import docseek.storage.SqliteIndexRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class DefaultIndexManagerIT {

    @TempDir
    Path dir;

    private Database db;
    private int reads;

    // counts how many files get read
    private final ExtractorFactory factory = new ExtractorFactory() {
        @Override
        public Optional<TextExtractor> forFile(Path file) {
            reads++;
            return super.forFile(file);
        }
    };

    @BeforeEach
    void setUp() {
        db = new Database(dir.resolve("test.db"));
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    private IndexManager manager() {
        return new DefaultIndexManager(new Crawler(), factory,
                TestAnalyzers.standard(), new SqliteIndexRepository(db));
    }

    private Path file(String name, String content) throws IOException {
        Path path = dir.resolve(name);
        Files.createDirectories(path.getParent());
        return Files.writeString(path, content);
    }

    private void indexFolders(IndexManager manager, String... names) {
        List<Path> folders = Arrays.stream(names).map(dir::resolve).toList();
        manager.indexFolders(folders, (done, total, f) -> {});
    }

    @Test
    void editedFileIsReindexed() throws IOException {
        file("docs/a.txt", "java");
        IndexManager m = manager();
        indexFolders(m, "docs");

        file("docs/a.txt", "python code");
        indexFolders(m, "docs");

        assertEquals(1, m.index().get("python").size());
        assertTrue(m.index().get("java").isEmpty());
        assertEquals(1, m.stats().documents());
    }

    @Test
    void deletedFileDisappears() throws IOException {
        Path a = file("docs/a.txt", "java");
        file("docs/b.txt", "python");
        IndexManager m = manager();
        indexFolders(m, "docs");

        Files.delete(a);
        indexFolders(m, "docs");

        assertEquals(1, m.stats().documents());
        assertTrue(m.index().get("java").isEmpty());
    }

    @Test
    void unchangedFilesAreNotReadAgainAfterARestart() throws IOException {
        file("docs/a.txt", "java");
        indexFolders(manager(), "docs");

        indexFolders(manager(), "docs");

        assertEquals(1, reads);
    }

    @Test
    void otherFoldersAreKept() throws IOException {
        file("one/a.txt", "java");
        file("two/b.txt", "python");
        IndexManager m = manager();
        indexFolders(m, "one", "two");

        indexFolders(m, "one");

        assertEquals(2, m.stats().documents());
    }

    @Test
    void reportsProgressForEachFile() throws IOException {
        file("docs/a.txt", "java");
        file("docs/b.txt", "python");
        List<Integer> steps = new ArrayList<>();

        manager().indexFolders(List.of(dir.resolve("docs")),
                (done, total, f) -> steps.add(done));

        assertEquals(List.of(1, 2), steps);
    }

    @Test
    void countsNewEditedAndDeletedFiles() throws IOException {
        file("notes/a.txt", "java");
        Path edited = file("notes/b.txt", "python");
        Path deleted = file("notes/c.txt", "ruby");
        IndexManager manager = manager();
        indexFolders(manager, "notes");
        assertEquals(0, manager.changedFiles(List.of(dir.resolve("notes"))));

        file("notes/new.txt", "kotlin");
        Files.writeString(edited, "python and more");
        Files.delete(deleted);
        assertEquals(3, manager.changedFiles(List.of(dir.resolve("notes"))));
    }

    @Test
    void readdedFolderCountsAsChanged() throws IOException {
        file("notes/a.txt", "java");
        file("notes/b.txt", "python");
        DefaultIndexManager manager = (DefaultIndexManager) manager();
        indexFolders(manager, "notes");
        for (var d : java.util.List.copyOf(manager.index().allDocuments())) {
            manager.index().remove(d);                   // what removing the folder does
        }
        manager.indexFolders(List.of(), (done, total, f) -> {});
        assertEquals(2, manager.changedFiles(List.of(dir.resolve("notes"))));
    }
}
