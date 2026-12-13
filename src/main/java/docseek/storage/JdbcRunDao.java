package docseek.storage;

import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class JdbcRunDao implements RunDao {

    private final Database database;

    public JdbcRunDao(Database database) {
        this.database = database;
    }

    public void insert(RunRow run) {
        String sql = "INSERT INTO runs (at, documents, folders) VALUES (?, ?, ?)";
        try (PreparedStatement s = database.connection().prepareStatement(sql)) {
            s.setLong(1, run.at());
            s.setLong(2, run.documents());
            s.setString(3, String.join("\n", run.folders().stream().map(Path::toString).toList()));
            s.executeUpdate();
        } catch (SQLException e) {
            throw new StorageException("Cannot save the run", e);
        }
    }

    public List<RunRow> findLast(int count) {
        String sql = "SELECT * FROM runs ORDER BY id DESC LIMIT ?";
        try (PreparedStatement s = database.connection().prepareStatement(sql)) {
            s.setInt(1, count);
            List<RunRow> runs = new ArrayList<>();
            try (ResultSet r = s.executeQuery()) {
                while (r.next()) {
                    runs.add(new RunRow(r.getLong("at"), r.getLong("documents"), folders(r.getString("folders"))));
                }
            }
            Collections.reverse(runs);                       // newest came first
            return runs;
        } catch (SQLException e) {
            throw new StorageException("Cannot read runs", e);
        }
    }

    public void deleteAll() {
        try (Statement s = database.connection().createStatement()) {
            s.executeUpdate("DELETE FROM runs");
        } catch (SQLException e) {
            throw new StorageException("Cannot delete runs", e);
        }
    }

    // one path per line, an empty text means no folders
    private static List<Path> folders(String text) {
        return text.isEmpty() ? List.of() : text.lines().map(Path::of).toList();
    }
}
