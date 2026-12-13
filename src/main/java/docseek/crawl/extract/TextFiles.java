package docseek.crawl.extract;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;

// reads a text file as UTF-8, or as Windows-1252 when it isn't valid UTF-8 (old Windows exports use it)
final class TextFiles {

    private static final Charset WINDOWS = Charset.forName("windows-1252");

    private TextFiles() {
    }

    static String read(Path file) throws IOException {
        try {
            return Files.readString(file);              // UTF-8, fails on a byte like 0xB7 ("·" in Windows-1252)
        } catch (CharacterCodingException e) {
            return new String(Files.readAllBytes(file), WINDOWS);
        }
    }
}
