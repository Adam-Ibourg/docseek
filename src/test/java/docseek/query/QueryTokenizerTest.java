package docseek.query;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static docseek.query.QueryTokenType.AND;
import static docseek.query.QueryTokenType.LPAREN;
import static docseek.query.QueryTokenType.NOT;
import static docseek.query.QueryTokenType.OR;
import static docseek.query.QueryTokenType.PHRASE;
import static docseek.query.QueryTokenType.RPAREN;
import static docseek.query.QueryTokenType.WORD;

class QueryTokenizerTest {

    private QueryTokenizer tokenizer;

    @BeforeEach
    void setUp() {
        tokenizer = new QueryTokenizer();
    }

    private static QueryToken token(QueryTokenType type, String text) {
        return new QueryToken(type, text);
    }

    @Test
    void emptyQueryGivesNoTokens() {
        assertTrue(tokenizer.tokenize("").isEmpty());
    }

    @Test
    void onlySpacesGivesNoTokens() {
        assertTrue(tokenizer.tokenize("   \t  ").isEmpty());
    }


    @Test
    void nonBreakingSpaceSplitsWords() {
        assertEquals(
                List.of(token(WORD, "java"), token(WORD, "search")),
                tokenizer.tokenize("java search"));
    }

    @Test
    void singleWord() {
        assertEquals(List.of(token(WORD, "java")), tokenizer.tokenize("java"));
    }

    @Test
    void wordsSplitOnSpaces() {
        assertEquals(
                List.of(token(WORD, "java"), token(WORD, "search")),
                tokenizer.tokenize("java search"));
    }

    @Test
    void extraSpacesAndTabsAreIgnored() {
        assertEquals(
                List.of(token(WORD, "java"), token(WORD, "search")),
                tokenizer.tokenize("  java \t   search  "));
    }

    @Test
    void wordKeepsOriginalCase() {
        assertEquals(List.of(token(WORD, "JaVa")), tokenizer.tokenize("JaVa"));
    }

    @Test
    void wordKeepsPunctuation() {
        assertEquals(List.of(token(WORD, "e-mail")), tokenizer.tokenize("e-mail"));
    }

    @Test
    void uppercaseOperators() {
        assertEquals(
                List.of(token(WORD, "a"), token(AND, "AND"), token(WORD, "b"),
                        token(OR, "OR"), token(WORD, "c"), token(NOT, "NOT"), token(WORD, "d")),
                tokenizer.tokenize("a AND b OR c NOT d"));
    }

    @Test
    void lowercaseOperatorsAreWords() {
        assertEquals(
                List.of(token(WORD, "and"), token(WORD, "or"), token(WORD, "not")),
                tokenizer.tokenize("and or not"));
    }

    @Test
    void mixedCaseOperatorsAreWords() {
        assertEquals(
                List.of(token(WORD, "And"), token(WORD, "Or"), token(WORD, "Not")),
                tokenizer.tokenize("And Or Not"));
    }

    @Test
    void operatorInsideWordIsWord() {
        assertEquals(List.of(token(WORD, "ANDROID")), tokenizer.tokenize("ANDROID"));
    }

    @Test
    void parentheses() {
        assertEquals(
                List.of(token(LPAREN, "("), token(WORD, "java"), token(RPAREN, ")")),
                tokenizer.tokenize("( java )"));
    }

    @Test
    void parenthesesStuckToWords() {
        assertEquals(
                List.of(token(LPAREN, "("), token(WORD, "java"), token(OR, "OR"),
                        token(WORD, "search"), token(RPAREN, ")")),
                tokenizer.tokenize("(java OR search)"));
    }

    @Test
    void nestedParentheses() {
        assertEquals(
                List.of(token(LPAREN, "("), token(LPAREN, "("), token(WORD, "java"),
                        token(RPAREN, ")"), token(RPAREN, ")")),
                tokenizer.tokenize("((java))"));
    }

    @Test
    void phrase() {
        assertEquals(List.of(token(PHRASE, "inverted index")), tokenizer.tokenize("\"inverted index\""));
    }

    @Test
    void phraseKeepsInnerTextAsWritten() {
        assertEquals(List.of(token(PHRASE, "State  of The Art")), tokenizer.tokenize("\"State  of The Art\""));
    }

    @Test
    void phraseBetweenWords() {
        assertEquals(
                List.of(token(WORD, "java"), token(PHRASE, "inverted index"), token(WORD, "search")),
                tokenizer.tokenize("java \"inverted index\" search"));
    }

    @Test
    void phraseStuckToWords() {
        assertEquals(
                List.of(token(WORD, "java"), token(PHRASE, "inverted index"), token(WORD, "search")),
                tokenizer.tokenize("java\"inverted index\"search"));
    }

    @Test
    void operatorsInsidePhraseStayText() {
        assertEquals(List.of(token(PHRASE, "cats AND dogs")), tokenizer.tokenize("\"cats AND dogs\""));
    }

    @Test
    void parenthesesInsidePhraseStayText() {
        assertEquals(List.of(token(PHRASE, "(java)")), tokenizer.tokenize("\"(java)\""));
    }

    @Test
    void twoPhrases() {
        assertEquals(
                List.of(token(PHRASE, "a b"), token(AND, "AND"), token(PHRASE, "c d")),
                tokenizer.tokenize("\"a b\" AND \"c d\""));
    }

    @Test
    void emptyPhrase() {
        assertEquals(List.of(token(PHRASE, "")), tokenizer.tokenize("\"\""));
    }

    @Test
    void unclosedPhraseRunsToTheEnd() {
        assertEquals(
                List.of(token(WORD, "java"), token(PHRASE, "inverted index")),
                tokenizer.tokenize("java \"inverted index"));
    }

    @Test
    void fullQuery() {
        assertEquals(
                List.of(token(WORD, "java"), token(AND, "AND"), token(LPAREN, "("),
                        token(WORD, "search"), token(OR, "OR"), token(PHRASE, "inverted index"),
                        token(RPAREN, ")")),
                tokenizer.tokenize("java AND (search OR \"inverted index\")"));
    }
}
