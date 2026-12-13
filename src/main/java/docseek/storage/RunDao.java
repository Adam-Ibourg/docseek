package docseek.storage;

import java.util.List;

public interface RunDao {
    void insert(RunRow run);
    List<RunRow> findLast(int count);   // oldest first
    void deleteAll();
}
