package docseek.storage;

import java.nio.file.Path;
import java.sql.*;

public class Database implements AutoCloseable {

    private final Connection connection;

    public Database(Path file) {
        try {
            connection = DriverManager.getConnection("jdbc:sqlite:" + file);
            createSchema();
        } catch (SQLException e) {
            throw new StorageException("Cannot open " + file, e);
        }
    }

    private void createSchema() throws SQLException {
        try (Statement s = connection.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS documents (
                        id INTEGER PRIMARY KEY, path TEXT NOT NULL UNIQUE,
                        size INTEGER NOT NULL, last_modified INTEGER NOT NULL,
                        length INTEGER NOT NULL, text TEXT NOT NULL)""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS terms (
                        id INTEGER PRIMARY KEY, term TEXT NOT NULL UNIQUE)""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS postings (
                        term_id INTEGER NOT NULL REFERENCES terms(id),
                        doc_id INTEGER NOT NULL REFERENCES documents(id),
                        positions TEXT NOT NULL,
                        PRIMARY KEY (term_id, doc_id))""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS folders (
                        position INTEGER PRIMARY KEY, path TEXT NOT NULL UNIQUE)""");
            s.execute("""
                    CREATE TABLE IF NOT EXISTS runs (
                        id INTEGER PRIMARY KEY, at INTEGER NOT NULL,
                        documents INTEGER NOT NULL, folders TEXT NOT NULL)""");
        }
    }

    Connection connection() {
        return connection;
    }

    // runs all of the work or none of it
    public void inTransaction(Runnable work) {
        try {
            connection.setAutoCommit(false);
            try {
                work.run();
                connection.commit();
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new StorageException("Transaction failed", e);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException e) {
            throw new StorageException("Cannot close the database", e);
        }
    }
}