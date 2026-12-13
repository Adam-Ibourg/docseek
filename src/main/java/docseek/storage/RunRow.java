package docseek.storage;

import java.nio.file.Path;
import java.util.List;

// one indexing run: when it ended (epoch millis), documents after it, and the folders it covered
public record RunRow(long at, long documents, List<Path> folders) {

    public RunRow {
        folders = List.copyOf(folders);
    }
}
