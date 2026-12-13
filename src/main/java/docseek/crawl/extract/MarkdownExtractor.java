package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class MarkdownExtractor implements TextExtractor {

    @Override
    public String extract(Path file) throws IOException {
        return Files.readString(file)
                .replaceAll("!?\\[([^\\]]*)\\]\\([^)]*\\)", "$1") // links and images
                .replaceAll("(?m)^\\s{0,3}(#{1,6}|>)\\s*", "")    // headings, quotes
                .replaceAll("[*`~]", "");                         // emphasis, code
    }
}