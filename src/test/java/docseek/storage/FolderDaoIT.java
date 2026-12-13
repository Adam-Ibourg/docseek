package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class FolderDaoIT {

    @TempDir
    Path dir;

    private Database db;
    private FolderDao dao;

    @BeforeEach
    void setUp() {
        db = new Database(dir.resolve("test.db"));
        dao = new JdbcFolderDao(db);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void emptyAtFirst() {
        assertEquals(List.of(), dao.findAll());
    }

    @Test
    void keepsTheOrder() {
        List<Path> folders = List.of(Path.of("C:/notes/M114"), Path.of("C:/notes/M111"));
        dao.saveAll(folders);
        assertEquals(folders, dao.findAll());
    }

    @Test
    void savingReplacesTheList() {
        dao.saveAll(List.of(Path.of("C:/notes"), Path.of("C:/code")));
        dao.saveAll(List.of(Path.of("C:/code")));
        assertEquals(List.of(Path.of("C:/code")), dao.findAll());
    }
}
