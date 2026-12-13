package docseek.storage;

import java.nio.file.Path;
import java.util.List;

// the folders the user picked on the Folders page, in their order
public interface FolderDao {
    List<Path> findAll();
    void saveAll(List<Path> folders);   // replaces the stored list
}
