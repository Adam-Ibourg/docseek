package docseek.storage;

import java.util.Collection;
import java.util.Map;

public interface TermDao {
    Map<String, Integer> insertAll(Collection<String> terms);   // returns the id given to each term
    Map<Integer, String> findAll();
    void deleteAll();
    long count();
}