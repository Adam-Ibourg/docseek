package docseek.snippet;

import static org.junit.jupiter.api.Assertions.*;

import docseek.analysis.TestAnalyzers;
import docseek.model.Document;
import java.util.List;
import org.junit.jupiter.api.Test;

class WindowSnippetMakerTest {

    private final SnippetMaker maker = new WindowSnippetMaker(TestAnalyzers.standard());

    private Snippet snippet(String text, String... terms) {
        return maker.make(new Document(1, "a.txt", text), List.of(terms));
    }

    private List<String> highlighted(Snippet s) {
        return s.highlights().stream()
                .map(h -> s.text().substring(h.start(), h.end()))
                .toList();
    }

    @Test
    void highlightsAreAtTheRightOffsets() {
        Snippet s = snippet("Java search engine", "search");

        assertEquals(List.of(new Span(5, 11)), s.highlights());
    }

    @Test
    void highlightsOtherFormsOfAWord() {
        assertEquals(List.of("Running"), highlighted(snippet("Running fast", "run")));
    }

    @Test
    void shortDocumentIsReturnedWhole() {
        assertEquals("Java engine", snippet("Java engine", "java").text());
    }

    @Test
    void emptyDocumentGivesEmptySnippet() {
        assertEquals("", snippet("", "java").text());
    }

    @Test
    void noMatchGivesTheFirstThirtyWords() {
        Snippet s = snippet("word ".repeat(40), "python");

        assertEquals(30, s.text().split(" ").length);
        assertTrue(s.highlights().isEmpty());
    }

    @Test
    void picksTheWindowWithTheMatches() {
        String text = "word ".repeat(40) + "java search " + "word ".repeat(40);

        Snippet s = snippet(text, "java", "search");

        assertEquals(List.of("java", "search"), highlighted(s));
    }

    @Test
    void prefersDifferentTermsOverRepeatedOnes() {
        String text = "java java java " + "word ".repeat(40) + "java search";

        assertTrue(highlighted(snippet(text, "java", "search")).contains("search"));
    }
}