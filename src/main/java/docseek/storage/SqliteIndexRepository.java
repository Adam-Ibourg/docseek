package docseek.storage;

import docseek.index.IndexStats;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;
import java.nio.file.Path;
import java.util.*;

public class SqliteIndexRepository implements IndexRepository {

    private final Database database;
    private final DocumentDao documents;
    private final TermDao terms;
    private final PostingDao postings;

    public SqliteIndexRepository(Database database) {
        this(database, new JdbcDocumentDao(database),
                new JdbcTermDao(database), new JdbcPostingDao(database));
    }

    SqliteIndexRepository(Database database, DocumentDao documents,
                          TermDao terms, PostingDao postings) {
        this.database = database;
        this.documents = documents;
        this.terms = terms;
        this.postings = postings;
    }

    public void save(InvertedIndex index) {
        Map<Path, FileStamp> stamps = new HashMap<>();
        for (Document d : index.allDocuments()) {
            stamps.put(d.path(), FileStamp.of(d.path()));
        }
        save(index, stamps);
    }

    // replaces everything stored; on failure the previous data stays
    public void save(InvertedIndex index, Map<Path, FileStamp> stamps) {
        database.inTransaction(() -> {
            postings.deleteAll();
            terms.deleteAll();
            documents.deleteAll();

            documents.insertAll(index.allDocuments().stream()
                    .map(d -> {
                        FileStamp s = stamps.getOrDefault(d.path(), FileStamp.MISSING);
                        return new DocumentRow(d, s.size(), s.lastModified(), index.docLength(d));
                    })
                    .toList());
            Map<String, Integer> ids = terms.insertAll(index.terms());
            postings.insertAll(index.terms().stream()
                    .flatMap(t -> index.get(t).stream().map(p -> new PostingRow(
                            ids.get(t), p.getDocument().id(), p.getPositions())))
                    .toList());
        });
    }

    public Map<Path, FileStamp> stamps() {
        Map<Path, FileStamp> stamps = new HashMap<>();
        for (DocumentRow row : documents.findAll()) {
            stamps.put(row.document().path(), new FileStamp(row.size(), row.lastModified()));
        }
        return stamps;
    }

    // rebuilds the in-memory index from the three tables
    public InvertedIndex load() {
        InvertedIndex index = new InvertedIndex();
        Map<Integer, Document> byId = new HashMap<>();
        for (DocumentRow row : documents.findAll()) {
            byId.put(row.document().id(), row.document());
            index.addDocument(row.document());
        }
        Map<Integer, String> termsById = terms.findAll();
        for (PostingRow row : postings.findAll()) {
            index.add(termsById.get(row.termId()),
                    new Posting(byId.get(row.docId()), row.positions()));
        }
        return index;
    }

    public IndexStats stats() {
        return new IndexStats(documents.count(), terms.count(), documents.averageLength());
    }
}