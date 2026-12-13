package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import docseek.model.Document;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;

class TermPostingDaoIT {

    @TempDir
    Path dir;

    private Database db;

    @BeforeEach
    void setUp() {
        db = new Database(dir.resolve("test.db"));
    }

    @AfterEach
    void tearDown() {
        db.close();
    }

    @Test
    void savesAndReadsTermsAndPostings() {
        new JdbcDocumentDao(db).insertAll(List.of(
                new DocumentRow(new Document(1, "a.txt", "java"), 4, 100, 1)));
        TermDao terms = new JdbcTermDao(db);
        PostingDao postings = new JdbcPostingDao(db);

        int id = terms.insertAll(List.of("java")).get("java");
        PostingRow row = new PostingRow(id, 1, List.of(1, 3));
        postings.insertAll(List.of(row));

        assertEquals(Map.of(id, "java"), terms.findAll());
        assertEquals(1, terms.count());
        assertEquals(List.of(row), postings.findAll());
    }

    @Test
    void addsTermsToAFilledTable() {
        TermDao terms = new JdbcTermDao(db);
        int java = terms.insertAll(List.of("java")).get("java");
        int index = terms.insertAll(List.of("index")).get("index");

        assertNotEquals(java, index);
        assertEquals(2, terms.count());
    }

    @Test
    void reusesTheIdOfAnExistingTerm() {
        TermDao terms = new JdbcTermDao(db);
        int java = terms.insertAll(List.of("java", "python")).get("java");

        Map<String, Integer> ids = terms.insertAll(List.of("java", "database"));

        assertEquals(java, ids.get("java"));
        assertTrue(ids.containsKey("database"));
        assertEquals(3, terms.count());
    }

    @Test
    void savingAPostingAgainReplacesItsPositions() {
        new JdbcDocumentDao(db).insertAll(List.of(
                new DocumentRow(new Document(1, "a.txt", "java"), 4, 100, 1)));
        int id = new JdbcTermDao(db).insertAll(List.of("java")).get("java");
        PostingDao postings = new JdbcPostingDao(db);

        postings.insertAll(List.of(new PostingRow(id, 1, List.of(0))));
        postings.insertAll(List.of(new PostingRow(id, 1, List.of(2, 5))));

        assertEquals(List.of(new PostingRow(id, 1, List.of(2, 5))), postings.findAll());
    }

}