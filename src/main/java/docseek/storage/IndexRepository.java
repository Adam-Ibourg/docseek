package docseek.storage;

import docseek.index.IndexStats;
import docseek.index.InvertedIndex;

import java.nio.file.Path;
import java.util.Map;

public interface IndexRepository {
    void save(InvertedIndex index);
    InvertedIndex load();
    IndexStats stats();
    void save(InvertedIndex index, Map<Path, FileStamp> stamps);  // saves the stamps taken when each file was read
    Map<Path, FileStamp> stamps();
}