package docseek.crawl;

import static org.junit.jupiter.api.Assertions.*;

import docseek.crawl.extract.*;
import docseek.model.Document;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileDocumentSourceTest {

    @TempDir
    Path root;

    private final ExtractorFactory factory = new ExtractorFactory();
    private final FileDocumentSource source =
            new FileDocumentSource(new Crawler(), factory);

    @Test
    void factoryPicksTheExtractorByExtension() {
        assertInstanceOf(TxtExtractor.class, factory.forFile(Path.of("a.txt")).orElseThrow());
        assertInstanceOf(MarkdownExtractor.class, factory.forFile(Path.of("a.md")).orElseThrow());
        assertInstanceOf(HtmlExtractor.class, factory.forFile(Path.of("a.HTML")).orElseThrow());
        assertInstanceOf(JavaExtractor.class, factory.forFile(Path.of("A.java")).orElseThrow());
    }

    @Test
    void factoryReturnsEmptyForAnUnknownType() {
        assertTrue(factory.forFile(Path.of("a.pdf")).isEmpty());
    }

    @Test
    void turnsFilesIntoDocumentsWithDifferentIds() throws IOException {
        Files.writeString(root.resolve("a.txt"), "first");
        Files.writeString(root.resolve("b.html"), "<p>second</p>");

        List<Document> documents = source.load(List.of(root));

        assertEquals(2, documents.size());
        assertNotEquals(documents.get(0).id(), documents.get(1).id());
        assertTrue(documents.stream().noneMatch(d -> d.text().contains("<p>")));
    }

    @Test
    void skipsAFileWithABadEncoding() throws IOException {
        Files.write(root.resolve("bad.txt"), new byte[] {(byte) 0xC3, 0x28});
        Files.writeString(root.resolve("good.txt"), "fine");

        List<Document> documents = source.load(List.of(root));

        assertEquals(1, documents.size());
        assertEquals("fine", documents.get(0).text());
    }
}