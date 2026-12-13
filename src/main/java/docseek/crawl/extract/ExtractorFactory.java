package docseek.crawl.extract;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Optional;

public class ExtractorFactory {

    public Optional<TextExtractor> forFile(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        String extension = name.substring(name.lastIndexOf('.') + 1);

        return Optional.ofNullable(switch (extension) {
            case "txt" -> new TxtExtractor();
            case "md" -> new MarkdownExtractor();
            case "html" -> new HtmlExtractor();
            case "java" -> new JavaExtractor();
            default -> null;
        });
    }
}