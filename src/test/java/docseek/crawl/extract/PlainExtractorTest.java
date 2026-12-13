package docseek.crawl.extract;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;

class PlainExtractorTest {

    @TempDir
    Path root;

    private Path file(String name, String content) throws IOException {
        return Files.writeString(root.resolve(name), content);
    }

    @Test
    void textFileIsReturnedAsItIs() throws IOException {
        Path f = file("a.txt", "Java search\nengine");

        assertEquals("Java search\nengine", new TxtExtractor().extract(f));
    }

    @Test
    void javaCamelCaseIsSplit() throws IOException {
        Path f = file("A.java", "IndexWriter indexWriter;");

        assertEquals("Index Writer index Writer;", new JavaExtractor().extract(f));
    }

    @Test
    void windowsEncodedFileIsReadToo() throws IOException {
        // "M114 · Software" saved by an old Windows tool: 0xB7 is not valid UTF-8
        Path f = Files.write(root.resolve("notes.txt"),
                "M114 \u00b7 Software".getBytes(java.nio.charset.Charset.forName("windows-1252")));

        assertEquals("M114 \u00b7 Software", new TxtExtractor().extract(f));
    }
}
