package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Path;

public interface TextExtractor {
    String extract(Path file) throws IOException;
}
