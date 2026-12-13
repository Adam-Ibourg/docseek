package docseek.storage;

import docseek.model.Document;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcDocumentDao implements DocumentDao {

    private final Database database;

    public JdbcDocumentDao(Database database) {
        this.database = database;
    }

    public void insertAll(List<DocumentRow> rows) {
        // a path that is already stored is updated and keeps its id
        String sql = "INSERT INTO documents (id, path, size, last_modified, length, text)"
                + " VALUES (?, ?, ?, ?, ?, ?)"
                + " ON CONFLICT(path) DO UPDATE SET size = excluded.size,"
                + " last_modified = excluded.last_modified,"
                + " length = excluded.length, text = excluded.text";
        try (PreparedStatement s = database.connection().prepareStatement(sql)) {
            for (DocumentRow row : rows) {
                s.setInt(1, row.document().id());
                s.setString(2, row.document().path().toString());
                s.setLong(3, row.size());
                s.setLong(4, row.lastModified());
                s.setInt(5, row.length());
                s.setString(6, row.document().text());
                s.addBatch();
            }
            s.executeBatch();
        } catch (SQLException e) {
            throw new StorageException("Cannot save documents", e);
        }
    }

    public List<DocumentRow> findAll() {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM documents ORDER BY id")) {
            List<DocumentRow> rows = new ArrayList<>();
            while (r.next()) {
                Document d = new Document(r.getInt("id"), r.getString("path"), r.getString("text"));
                rows.add(new DocumentRow(d, r.getLong("size"),
                        r.getLong("last_modified"), r.getInt("length")));
            }
            return rows;
        } catch (SQLException e) {
            throw new StorageException("Cannot read documents", e);
        }
    }

    public void deleteAll() {
        try (Statement s = database.connection().createStatement()) {
            s.executeUpdate("DELETE FROM documents");
        } catch (SQLException e) {
            throw new StorageException("Cannot delete documents", e);
        }
    }

    public long count() {
        return (long) number("SELECT COUNT(*) FROM documents");
    }

    public double averageLength() {
        return number("SELECT AVG(length) FROM documents");
    }

    // reads a single value, an empty table gives 0
    private double number(String sql) {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery(sql)) {
            return r.getDouble(1);
        } catch (SQLException e) {
            throw new StorageException("Cannot read statistics", e);
        }
    }
}