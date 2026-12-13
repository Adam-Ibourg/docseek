package docseek.crawl.extract;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class MarkupExtractorTest {

    @TempDir
    Path root;

    private Path file(String name, String content) throws IOException {
        return Files.writeString(root.resolve(name), content);
    }

    @Test
    void markdownSymbolsAndUrlsAreRemoved() throws IOException {
        Path f = file("a.md", "# Title\n**bold** [guide](http://example.com)");

        String text = new MarkdownExtractor().extract(f);

        assertTrue(text.contains("Title"));
        assertTrue(text.contains("bold"));
        assertTrue(text.contains("guide"));
        assertFalse(text.contains("#"));
        assertFalse(text.contains("*"));
        assertFalse(text.contains("example"));
    }

    @Test
    void htmlTagsScriptsAndStylesAreRemoved() throws IOException {
        Path f = file("a.html",
                "<style>p {color: red}</style><p>Hello</p><p>World</p>"
                        + "<SCRIPT type=\"x\">\nvar a = 1;\n</SCRIPT>");

        String text = new HtmlExtractor().extract(f);

        assertEquals("Hello World", text.trim().replaceAll("\\s+", " "));
    }
}