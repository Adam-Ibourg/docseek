package docseek.model;

import java.nio.file.Path;

public record Document(int id, Path path, String text) {

    public Document {
        if (path == null) {
            throw new NullPointerException("path can't be null");
        }
        if (text == null) {
            throw new NullPointerException("text can't be null");
        }
        path = path.toAbsolutePath().normalize();
    }

    public Document(int id, String path, String text) { 
        this(id, Path.of(path), text);
    }
}
