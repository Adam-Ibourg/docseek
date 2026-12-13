package docseek.crawl;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CrawlerTest {

    @TempDir
    Path root;

    private final Crawler crawler = new Crawler();

    private Path file(String name) throws IOException {
        Path path = root.resolve(name);
        Files.createDirectories(path.getParent());
        return Files.writeString(path, "content");
    }

    @Test
    void findsFilesInNestedFolders() throws IOException {
        Path top = file("a.txt");
        Path deep = file("one/two/b.txt");

        assertEquals(Set.of(top, deep), Set.copyOf(crawler.crawl(List.of(root))));
    }

    @Test
    void keepsOnlySupportedExtensions() throws IOException {
        Set<Path> expected = Set.of(
                file("a.txt"), file("b.md"), file("c.html"), file("D.JAVA"));
        file("image.png");
        file("noextension");

        assertEquals(expected, Set.copyOf(crawler.crawl(List.of(root))));
    }

    @Test
    void emptyFolderGivesEmptyList() {
        assertTrue(crawler.crawl(List.of(root)).isEmpty());
    }

    @Test
    void ignoresAFolderThatDoesNotExist() {
        assertTrue(crawler.crawl(List.of(root.resolve("missing"))).isEmpty());
    }

    @Test
    void returnsAFileOnceWhenFoldersOverlap() throws IOException {
        Path nested = file("sub/a.txt");

        List<Path> found = crawler.crawl(List.of(root, root.resolve("sub")));

        assertEquals(List.of(nested), found);
    }

    @Test
    void skipsHiddenFoldersAndNodeModules() throws IOException {
        Path kept = file("src/a.java");
        file(".git/b.txt");
        file(".idea/c.txt");
        file("node_modules/d.md");

        assertEquals(List.of(kept), crawler.crawl(List.of(root)));
    }

    @Test
    void searchesAHiddenFolderChosenByTheUser() throws IOException {
        Path note = file(".notes/a.txt");

        assertEquals(List.of(note), crawler.crawl(List.of(root.resolve(".notes"))));
    }

    @Test
    void fileTypesCanBeTurnedOff() throws IOException {
        Path notes = file("a.md");
        file("b.txt");
        crawler.setExtensions(Set.of(".md"));
        assertEquals(List.of(notes), crawler.crawl(List.of(root)));
    }
}
