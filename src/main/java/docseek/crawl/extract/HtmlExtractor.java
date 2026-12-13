package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class HtmlExtractor implements TextExtractor {

    @Override
    public String extract(Path file) throws IOException {
        return Files.readString(file)
                .replaceAll("(?is)<(script|style)\\b[^>]*>.*?</\\1\\s*>", " ")
                .replaceAll("(?s)<!--.*?-->", " ")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&amp;", "&");
    }
}