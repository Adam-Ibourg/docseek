package docseek.storage;

import java.sql.*;
import java.util.*;

public class JdbcTermDao implements TermDao {

    private final Database database;

    public JdbcTermDao(Database database) {
        this.database = database;
    }

    // adds only the new terms and returns the id of every term given
    public Map<String, Integer> insertAll(Collection<String> terms) {
        Map<String, Integer> ids = new HashMap<>();
        Connection c = database.connection();
        try (PreparedStatement insert = c.prepareStatement(
                "INSERT OR IGNORE INTO terms (term) VALUES (?)");
             PreparedStatement select = c.prepareStatement(
                     "SELECT id FROM terms WHERE term = ?")) {
            for (String term : terms) {
                insert.setString(1, term);
                insert.executeUpdate();

                select.setString(1, term);
                try (ResultSet r = select.executeQuery()) {
                    if (r.next()) {
                        ids.put(term, r.getInt("id"));      // SQLite picks each id, so this also works when the table already has terms
                    } else {
                        throw new SQLException("Could not find ID for term: " + term);
                    }
                }
            }
            return ids;
        } catch (SQLException e) {
            throw new StorageException("Cannot save terms", e);
        }
    }

    public Map<Integer, String> findAll() {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery("SELECT id, term FROM terms")) {
            Map<Integer, String> terms = new HashMap<>();
            while (r.next()) {
                terms.put(r.getInt("id"), r.getString("term"));
            }
            return terms;
        } catch (SQLException e) {
            throw new StorageException("Cannot read terms", e);
        }
    }

    public void deleteAll() {
        try (Statement s = database.connection().createStatement()) {
            s.executeUpdate("DELETE FROM terms");
        } catch (SQLException e) {
            throw new StorageException("Cannot delete terms", e);
        }
    }

    public long count() {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery("SELECT COUNT(*) FROM terms")) {
            return r.getLong(1);
        } catch (SQLException e) {
            throw new StorageException("Cannot count terms", e);
        }
    }
}