package docseek.storage;

import docseek.index.IndexStats;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;
import java.io.IOException;
import java.nio.file.Files;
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

    // replaces everything stored; on failure the previous data stays
    public void save(InvertedIndex index) {
        database.inTransaction(() -> {
            postings.deleteAll();
            terms.deleteAll();
            documents.deleteAll();

            documents.insertAll(index.allDocuments().stream()
                    .map(d -> toRow(d, index.docLength(d)))
                    .toList());
            Map<String, Integer> ids = terms.insertAll(index.terms());
            postings.insertAll(index.terms().stream()
                    .flatMap(t -> index.get(t).stream().map(p -> new PostingRow(
                            ids.get(t), p.getDocument().id(), p.getPositions())))
                    .toList());
        });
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

    // size and date let re-indexing detect changes; 0 if the file is gone
    private DocumentRow toRow(Document d, int length) {
        Path file = d.path();
        try {
            if (Files.exists(file)) {
                return new DocumentRow(d, Files.size(file),
                        Files.getLastModifiedTime(file).toMillis(), length);
            }
        } catch (IOException e) {
            System.err.println("Cannot read details of " + file + ": " + e);
        }
        return new DocumentRow(d, 0, 0, length);
    }
}