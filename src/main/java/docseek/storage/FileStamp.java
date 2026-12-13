package docseek.storage;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

// size and date of a file, used to tell whether it changed
public record FileStamp(long size, long lastModified) {

    public static final FileStamp MISSING = new FileStamp(0, 0);

    public static FileStamp of(Path file) {
        try {
            return new FileStamp(Files.size(file), Files.getLastModifiedTime(file).toMillis());
        } catch (IOException e) {
            return MISSING;
        }
    }
}