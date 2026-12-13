package docseek.storage;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.sql.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DatabaseIT {

    @TempDir
    Path dir;

    @Test
    void failedWorkIsRolledBack() throws SQLException {
        try (Database db = new Database(dir.resolve("test.db"));
             Statement s = db.connection().createStatement()) {

            assertThrows(IllegalStateException.class, () -> db.inTransaction(() -> {
                try {
                    s.execute("INSERT INTO terms (term) VALUES ('java')");
                } catch (SQLException e) {
                    throw new AssertionError(e);
                }
                throw new IllegalStateException("Simulated failure");
            }));

            try (ResultSet r = s.executeQuery("SELECT COUNT(*) FROM terms")) {
                assertEquals(0, r.getInt(1));
            }
        }
    }
}