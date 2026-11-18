package docseek.analysis;

import analysis.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimpleTokenizerTest {
    private Tokenizer tokenizer;

    @BeforeEach
    void setUp() {
        tokenizer = new SimpleTokenizer();
    }


    @Test
    void splitOnNonLetters(){
        String text = "java,index;search-engine_test.docs/files(query)42ranking!";

        assertEquals(
                List.of("java", "index", "search", "engine", "test", "docs", "files", "query", "ranking"),
                tokenizer.tokenize(text)
        );
    }

    @Test
    void lowercasesAllTokens(){
        String text = "Java INDEX SeArCh";

        assertEquals(
                List.of("java", "index", "search"),
                tokenizer.tokenize(text)
        );
    }
}
