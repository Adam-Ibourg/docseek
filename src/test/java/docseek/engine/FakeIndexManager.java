package docseek.engine;

import docseek.analysis.Analyzer;
import docseek.index.IndexManager;
import docseek.index.IndexStats;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.index.ProgressListener;
import docseek.model.Document;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// In-memory stand-in for the real IndexManager: "files on disk" are a map of documents.
public class FakeIndexManager implements IndexManager {

    private final Map<Path, Document> disk = new LinkedHashMap<>();
    private final InvertedIndex index = new InvertedIndex();
    private final Indexer indexer;

    public FakeIndexManager(Analyzer analyzer) {
        this.indexer = new Indexer(analyzer, index);
    }

    // a new or changed file
    public void putFile(Document document) {
        disk.put(document.path(), document);
    }

    public void deleteFile(String path) {
        disk.remove(Path.of(path).toAbsolutePath().normalize());
    }

    @Override
    public void indexFolders(List<Path> folders, ProgressListener listener) {
        List<Document> found = disk.values().stream()
                .filter(d -> isInside(d.path(), folders))
                .toList();

        // files that are gone from disk leave the index
        for (Document old : new ArrayList<>(index.allDocuments())) {
            if (isInside(old.path(), folders) && !disk.containsKey(old.path())) {
                index.remove(old);
            }
        }

        int done = 0;
        for (Document d : found) {
            indexer.index(d);
            done++;
            listener.onProgress(done, found.size(), d.path());
        }
    }

    @Override
    public int changedFiles(List<Path> folders) {
        int changed = 0;
        for (Document d : disk.values()) {
            if (isInside(d.path(), folders) && !index.allDocuments().contains(d)) {
                changed++;                                   // new, or its text changed
            }
        }
        for (Document d : index.allDocuments()) {
            if (!disk.containsKey(d.path()) || !isInside(d.path(), folders)) {
                changed++;                                   // gone
            }
        }
        return changed;
    }

    @Override
    public InvertedIndex index() {
        return index;
    }

    @Override
    public IndexStats stats() {
        return new IndexStats(index.docCount(), index.terms().size(), index.averageDocLength());
    }

    private static boolean isInside(Path file, List<Path> folders) {
        return folders.stream().anyMatch(f -> file.startsWith(f.toAbsolutePath().normalize()));
    }
}
