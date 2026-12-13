package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class RunDaoIT {

    @TempDir
    Path dir;

    private Database db;
    private RunDao dao;

    @BeforeEach
    void setUp() {
        db = new Database(dir.resolve("test.db"));
        dao = new JdbcRunDao(db);
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void savesAndReadsARun() {
        RunRow run = new RunRow(100, 42, List.of(Path.of("C:/notes"), Path.of("C:/code")));
        dao.insert(run);
        assertEquals(List.of(run), dao.findLast(10));
    }

    @Test
    void lastRunsOldestFirst() {
        for (int i = 1; i <= 5; i++) {
            dao.insert(new RunRow(i, i * 10, List.of()));
        }
        assertEquals(List.of(30L, 40L, 50L),
                dao.findLast(3).stream().map(RunRow::documents).toList());
    }

    @Test
    void runWithoutFolders() {
        dao.insert(new RunRow(1, 0, List.of()));
        assertEquals(List.of(), dao.findLast(1).get(0).folders());
    }

    @Test
    void deleteAllEmptiesTheHistory() {
        dao.insert(new RunRow(1, 3, List.of()));
        dao.deleteAll();
        assertEquals(List.of(), dao.findLast(10));
    }
}
