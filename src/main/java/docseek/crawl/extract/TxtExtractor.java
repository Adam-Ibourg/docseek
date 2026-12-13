package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Path;

public class TxtExtractor implements TextExtractor{

    public String extract(Path file) throws IOException {
        return TextFiles.read(file);
    }
}