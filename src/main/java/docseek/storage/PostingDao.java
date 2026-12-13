package docseek.storage;

import java.util.List;

public interface PostingDao {
    void insertAll(List<PostingRow> rows);
    List<PostingRow> findAll();
    void deleteAll();
}