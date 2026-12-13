package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import docseek.model.Document;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class DocumentDaoIT {

    @TempDir
    Path dir;

    private Database db;
    private DocumentDao dao;

    @BeforeEach
    void setUp() {
        db = new Database(dir.resolve("test.db"));
        dao = new JdbcDocumentDao(db);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void savesAndReadsDocuments() {
        DocumentRow row = new DocumentRow(new Document(1, "a.txt", "java"), 4, 100, 1);
        dao.insertAll(List.of(row));

        assertEquals(List.of(row), dao.findAll());
        assertEquals(1, dao.count());
        assertEquals(1.0, dao.averageLength(), 1e-9);
    }

    @Test
    void emptyTableHasZeroStats() {
        assertEquals(0, dao.count());
        assertEquals(0.0, dao.averageLength(), 1e-9);
    }

    @Test
    void savingTheSamePathAgainUpdatesIt() {
        dao.insertAll(List.of(new DocumentRow(new Document(1, "a.txt", "java"), 4, 100, 1)));
        dao.insertAll(List.of(new DocumentRow(new Document(7, "a.txt", "python"), 6, 200, 1)));

        assertEquals(1, dao.count());
        assertEquals(new Document(1, "a.txt", "python"), dao.findAll().get(0).document());
    }

}