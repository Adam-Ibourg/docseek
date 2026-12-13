package docseek.storage;

import docseek.index.IndexStats;
import docseek.index.InvertedIndex;

public interface IndexRepository {
    void save(InvertedIndex index);
    InvertedIndex load();
    IndexStats stats();
}