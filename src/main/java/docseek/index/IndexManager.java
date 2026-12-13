package docseek.index;

import java.nio.file.Path;
import java.util.List;

public interface IndexManager {
    void indexFolders(List<Path> folders, ProgressListener listener);
    InvertedIndex index();
    IndexStats stats();
}