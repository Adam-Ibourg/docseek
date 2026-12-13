package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;

public class JavaExtractor implements TextExtractor {

    // indexWriter -> index|Writer, HTMLParser -> HTML|Parser
    private static final Pattern CAMEL_CASE = Pattern.compile(
            "(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])");

    @Override
    public String extract(Path file) throws IOException {
        return CAMEL_CASE.matcher(Files.readString(file)).replaceAll(" ");
    }
}