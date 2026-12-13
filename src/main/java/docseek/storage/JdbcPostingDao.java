package docseek.storage;

import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

public class JdbcPostingDao implements PostingDao {

    private final Database database;

    public JdbcPostingDao(Database database) {
        this.database = database;
    }

    public void insertAll(List<PostingRow> rows) {
        // an existing term and document pair gets the new positions
        String sql = "INSERT INTO postings (term_id, doc_id, positions) VALUES (?, ?, ?)"
                + " ON CONFLICT(term_id, doc_id) DO UPDATE SET positions = excluded.positions";
        try (PreparedStatement s = database.connection().prepareStatement(sql)) {
            for (PostingRow row : rows) {
                s.setInt(1, row.termId());
                s.setInt(2, row.docId());
                s.setString(3, join(row.positions()));
                s.addBatch();
            }
            s.executeBatch();
        } catch (SQLException e) {
            throw new StorageException("Cannot save postings", e);
        }
    }

    public List<PostingRow> findAll() {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery("SELECT * FROM postings ORDER BY term_id, doc_id")) {
            List<PostingRow> rows = new ArrayList<>();
            while (r.next()) {
                rows.add(new PostingRow(r.getInt("term_id"), r.getInt("doc_id"),
                        split(r.getString("positions"))));
            }
            return rows;
        } catch (SQLException e) {
            throw new StorageException("Cannot read postings", e);
        }
    }

    public void deleteAll() {
        try (Statement s = database.connection().createStatement()) {
            s.executeUpdate("DELETE FROM postings");
        } catch (SQLException e) {
            throw new StorageException("Cannot delete postings", e);
        }
    }

    // positions are stored as text, e.g. [1, 3] -> "1,3"
    private static String join(List<Integer> positions) {
        return positions.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private static List<Integer> split(String positions) {
        return Arrays.stream(positions.split(",")).map(Integer::valueOf).toList();
    }
}