package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.index.IndexStats;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class IndexRepositoryIT {

    @TempDir
    Path dir;

    private InvertedIndex indexOf(Document... documents) {
        InvertedIndex index = new InvertedIndex();
        new Indexer(TestAnalyzers.standard(), index).indexAll(List.of(documents));
        return index;
    }

    private final Document d1 = new Document(1, "a.txt", "the java index java");
    private final Document d2 = new Document(2, "b.txt", "the and");

    @Test
    void indexSurvivesARestart() {
        try (Database db = new Database(dir.resolve("test.db"))) {
            new SqliteIndexRepository(db).save(indexOf(d1, d2));
        }

        try (Database db = new Database(dir.resolve("test.db"))) {
            InvertedIndex loaded = new SqliteIndexRepository(db).load();

            assertEquals(java.util.Set.of(d1, d2), loaded.allDocuments());
            assertEquals(List.of(1, 3), loaded.get("java").get(0).getPositions());
            assertEquals(3, loaded.docLength(d1));
        }
    }

    @Test
    void statsMatchTheIndexInMemory() {
        InvertedIndex index = indexOf(d1, d2);
        try (Database db = new Database(dir.resolve("test.db"))) {
            IndexRepository repository = new SqliteIndexRepository(db);
            repository.save(index);
            IndexStats stats = repository.stats();

            assertEquals(index.docCount(), stats.documents());
            assertEquals(index.terms().size(), stats.terms());
            assertEquals(index.averageDocLength(), stats.averageLength(), 1e-9);
        }
    }

    @Test
    void failedSaveKeepsThePreviousData() {
        try (Database db = new Database(dir.resolve("test.db"))) {
            new SqliteIndexRepository(db).save(indexOf(d1));

            PostingDao failing = new JdbcPostingDao(db) {
                @Override
                public void insertAll(List<PostingRow> rows) {
                    throw new IllegalStateException("boom");
                }
            };
            IndexRepository broken = new SqliteIndexRepository(
                    db, new JdbcDocumentDao(db), new JdbcTermDao(db), failing);

            assertThrows(IllegalStateException.class,
                    () -> broken.save(indexOf(d2)));
            assertEquals(java.util.Set.of(d1),
                    new SqliteIndexRepository(db).load().allDocuments());
        }
    }

    @Test
    void keepsTheGivenStamps() {
        try (Database db = new Database(dir.resolve("test.db"))) {
            IndexRepository repository = new SqliteIndexRepository(db);
            var stamps = java.util.Map.of(Path.of("a.txt"), new FileStamp(5, 100));
            repository.save(indexOf(d1), stamps);

            assertEquals(stamps, repository.stamps());
        }
    }

}