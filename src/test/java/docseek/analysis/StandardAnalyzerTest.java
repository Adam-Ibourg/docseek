package docseek.analysis;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.model.Token;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StandardAnalyzerTest {

    private StandardAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        analyzer = new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
    }

    @Test
    void lowercasesAndStems() {
        assertEquals(
                List.of(new Token("run", 0), new Token("dog", 1)),
                analyzer.analyze("Running Dogs"));
    }

    @Test
    void removesStopwords() {
        assertEquals(List.of(new Token("cat", 1)), analyzer.analyze("the cat"));
    }

    @Test
    void keepsOriginalPositionsAfterStopwordRemoval() {
        assertEquals(
                List.of(new Token("world", 1), new Token("java", 3)),
                analyzer.analyze("the world of java"));
    }

    @Test
    void repeatedWordKeepsEachPosition() {
        assertEquals(
                List.of(new Token("java", 0), new Token("java", 1)),
                analyzer.analyze("java java"));
    }

    @Test
    void emptyTextGivesNoTokens() {
        assertTrue(analyzer.analyze("").isEmpty());
    }

    @Test
    void sameTextGivesSameTokens() {
        assertEquals(analyzer.analyze("Running Dogs"), analyzer.analyze("Running Dogs"));
    }
}