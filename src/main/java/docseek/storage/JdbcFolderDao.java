package docseek.storage;

import java.nio.file.Path;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcFolderDao implements FolderDao {

    private final Database database;

    public JdbcFolderDao(Database database) {
        this.database = database;
    }

    public List<Path> findAll() {
        try (Statement s = database.connection().createStatement();
             ResultSet r = s.executeQuery("SELECT path FROM folders ORDER BY position")) {
            List<Path> folders = new ArrayList<>();
            while (r.next()) {
                folders.add(Path.of(r.getString("path")));
            }
            return folders;
        } catch (SQLException e) {
            throw new StorageException("Cannot read folders", e);
        }
    }

    public void saveAll(List<Path> folders) {
        database.inTransaction(() -> {
            try (Statement delete = database.connection().createStatement();
                 PreparedStatement insert = database.connection()
                         .prepareStatement("INSERT INTO folders (position, path) VALUES (?, ?)")) {
                delete.executeUpdate("DELETE FROM folders");
                for (int i = 0; i < folders.size(); i++) {
                    insert.setInt(1, i);
                    insert.setString(2, folders.get(i).toString());
                    insert.addBatch();
                }
                insert.executeBatch();
            } catch (SQLException e) {
                throw new StorageException("Cannot save folders", e);
            }
        });
    }
}
