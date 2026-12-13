package docseek.index;

import docseek.analysis.Analyzer;
import docseek.crawl.Crawler;
import docseek.crawl.extract.ExtractorFactory;
import docseek.crawl.extract.TextExtractor;
import docseek.model.Document;
import docseek.storage.FileStamp;
import docseek.storage.IndexRepository;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

public class DefaultIndexManager implements IndexManager {

    private final Crawler crawler;
    private final ExtractorFactory factory;
    private final IndexRepository repository;
    private final InvertedIndex index;
    private final Indexer indexer;
    private final Map<Path, FileStamp> stamps;

    public DefaultIndexManager(Crawler crawler, ExtractorFactory factory,
                               Analyzer analyzer, IndexRepository repository) {
        this.crawler = crawler;
        this.factory = factory;
        this.repository = repository;
        this.index = repository.load();
        this.indexer = new Indexer(analyzer, index);
        this.stamps = new HashMap<>(repository.stamps());
    }

    // reads only new or changed files, folders not listed are left alone
    public void indexFolders(List<Path> folders, ProgressListener listener) {
        List<Path> files = crawler.crawl(folders);
        Map<Path, Document> known = index.allDocuments().stream()
                .collect(Collectors.toMap(Document::path, d -> d));
        removeDeleted(folders, files, known.values());

        int nextId = known.values().stream().mapToInt(Document::id).max().orElse(0) + 1;
        int done = 0;
        for (Path file : files) {
            Document old = known.get(file);
            FileStamp stamp = FileStamp.of(file);
            if (old == null || !stamp.equals(stamps.get(file))) {
                // an edited file keeps its id
                update(file, old != null ? old.id() : nextId++, stamp);
            }
            listener.onProgress(++done, files.size(), file);
        }
        repository.save(index, stamps);
    }

    // for "3 files changed since the last index" on the stats page
    public int changedFiles(List<Path> folders) {
        List<Path> files = crawler.crawl(folders);
        Set<Path> indexed = index.allDocuments().stream().map(Document::path).collect(Collectors.toSet());
        int changed = 0;
        for (Path file : files) {
            // not indexed (new, or its folder was removed and added back) or edited
            if (!indexed.contains(file) || !FileStamp.of(file).equals(stamps.get(file))) {
                changed++;
            }
        }
        Set<Path> found = new HashSet<>(files);
        for (Document d : index.allDocuments()) {
            if (!found.contains(d.path())) {
                changed++;                                   // deleted, or its folder was removed
            }
        }
        return changed;
    }

    public InvertedIndex index() {
        return index;
    }

    public IndexStats stats() {
        return new IndexStats(index.docCount(), index.terms().size(), index.averageDocLength());
    }

    // forgets files that were under these folders but are no longer found
    private void removeDeleted(List<Path> folders, List<Path> files,
                               Collection<Document> known) {
        Set<Path> found = new HashSet<>(files);
        for (Document d : known) {
            boolean inScope = folders.stream()
                    .anyMatch(f -> d.path().startsWith(f.toAbsolutePath().normalize()));
            if (inScope && !found.contains(d.path())) {
                index.remove(d);
                stamps.remove(d.path());
            }
        }
    }

    // reads one file and replaces whatever was indexed for it
    private void update(Path file, int id, FileStamp stamp) {
        Optional<TextExtractor> extractor = factory.forFile(file);
        if (extractor.isEmpty()) return;
        try {
            indexer.index(new Document(id, file, extractor.get().extract(file)));
            stamps.put(file, stamp);
        } catch (IOException e) {
            // drop the old version rather than show outdated text
            index.remove(new Document(id, file, ""));
            stamps.remove(file);
            System.err.println("Skipped " + file + ": " + e);
        }
    }

}