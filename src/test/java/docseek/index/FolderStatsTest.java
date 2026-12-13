package docseek.index;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.model.Document;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FolderStatsTest {

    private final Path one = Path.of("one").toAbsolutePath();
    private final Path two = Path.of("two").toAbsolutePath();

    private IndexManager manager() {
        InvertedIndex index = new InvertedIndex();
        new Indexer(TestAnalyzers.standard(), index).indexAll(List.of(
                new Document(1, one.resolve("a.txt"), "java index"),
                new Document(2, one.resolve("sub/b.md"), "java"),
                new Document(3, two.resolve("c.txt"), "python")));

        return new IndexManager() {
            @Override
            public void indexFolders(List<Path> folders, ProgressListener listener) {}

            @Override
            public InvertedIndex index() {
                return index;
            }

            @Override
            public IndexStats stats() {
                return null;
            }
        };
    }

    @Test
    void givesStatsForEachFolder() {
        Map<Path, IndexStats> stats = manager().folderStats(List.of(one, two));

        assertEquals(new IndexStats(2, 2, 1.5), stats.get(one));
        assertEquals(new IndexStats(1, 1, 1.0), stats.get(two));
    }

    @Test
    void countsDocumentsPerExtension() {
        assertEquals(Map.of("md", 1L, "txt", 2L), manager().extensionCounts());
    }
}