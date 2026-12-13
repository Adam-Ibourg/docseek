package docseek.storage;

import java.util.List;

public interface DocumentDao {
    void insertAll(List<DocumentRow> rows);
    List<DocumentRow> findAll();
    void deleteAll();
    long count();
    double averageLength();
}