package docseek.model;

public record Document(int id, String path, String text) {
    public Document {
        if (path == null) throw new NullPointerException("path can't be null");
        if (text == null) throw new NullPointerException("text can't be null");
    }
}
