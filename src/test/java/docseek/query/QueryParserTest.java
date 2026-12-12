package docseek.query;

// Disabled until the query tokenizer is done. Uncomment when starting the parser.
/*

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import docseek.analysis.PorterStemmer;
import docseek.analysis.SimpleTokenizer;
import docseek.analysis.StandardAnalyzer;
import docseek.analysis.StopwordFilter;
import docseek.model.Token;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QueryParserTest {

    private QueryParser parser;

    @BeforeEach
    void setUp() {
        parser = new QueryParser(new StandardAnalyzer(new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer()));
    }

    // small helpers so expected trees stay readable

    private static QueryNode term(String term) {
        return new TermNode(term);
    }

    private static QueryNode and(QueryNode left, QueryNode right) {
        return new AndNode(left, right);
    }

    private static QueryNode or(QueryNode left, QueryNode right) {
        return new OrNode(left, right);
    }

    private static QueryNode not(QueryNode left, QueryNode right) {
        return new NotNode(left, right);
    }

    private static QueryNode phrase(Token... tokens) {
        return new PhraseNode(List.of(tokens));
    }

    private static Token at(String term, int position) {
        return new Token(term, position);
    }

    @Nested
    class Terms {

        @Test
        void singleTerm() {
            assertEquals(term("java"), parser.parse("java"));
        }

        @Test
        void termIsLowercased() {
            assertEquals(term("java"), parser.parse("JAVA"));
        }

        @Test
        void termIsStemmed() {
            assertEquals(term("run"), parser.parse("Running"));
        }

        @Test
        void spacesAroundTermAreIgnored() {
            assertEquals(term("java"), parser.parse("   java   "));
        }

        @Test
        void wordSplitByAnalyzerBecomesPhrase() {
            assertEquals(phrase(at("e", 0), at("mail", 1)), parser.parse("e-mail"));
        }
    }

    @Nested
    class Or {

        @Test
        void spaceMeansOr() {
            assertEquals(or(term("java"), term("search")), parser.parse("java search"));
        }

        @Test
        void explicitOr() {
            assertEquals(or(term("java"), term("search")), parser.parse("java OR search"));
        }

        @Test
        void spaceAndOrGiveSameTree() {
            assertEquals(parser.parse("java OR search"), parser.parse("java search"));
        }

        @Test
        void threeTermsGroupFromTheLeft() {
            assertEquals(
                    or(or(term("java"), term("search")), term("engin")),
                    parser.parse("java search engine"));
        }

        @Test
        void mixingSpaceAndOrGroupsFromTheLeft() {
            assertEquals(
                    or(or(term("java"), term("search")), term("engin")),
                    parser.parse("java OR search engine"));
        }
    }

    @Nested
    class And {

        @Test
        void twoTerms() {
            assertEquals(and(term("java"), term("search")), parser.parse("java AND search"));
        }

        @Test
        void threeTermsGroupFromTheLeft() {
            assertEquals(
                    and(and(term("java"), term("search")), term("engin")),
                    parser.parse("java AND search AND engine"));
        }
    }

    @Nested
    class Not {

        @Test
        void twoTerms() {
            assertEquals(not(term("java"), term("python")), parser.parse("java NOT python"));
        }

        @Test
        void chainGroupsFromTheLeft() {
            assertEquals(
                    not(not(term("java"), term("python")), term("kotlin")),
                    parser.parse("java NOT python NOT kotlin"));
        }

        @Test
        void andNotMeansNot() {
            assertEquals(not(term("java"), term("python")), parser.parse("java AND NOT python"));
        }

        @Test
        void notAloneGivesNothing() {
            assertNull(parser.parse("NOT python"));
        }

        @Test
        void notAtTheStartOfAGroupGivesNothingForThatGroup() {
            assertEquals(term("java"), parser.parse("java OR (NOT python)"));
        }
    }

    @Nested
    class Precedence {

        @Test
        void andBindsTighterThanOr() {
            assertEquals(
                    or(term("java"), and(term("search"), term("engin"))),
                    parser.parse("java OR search AND engine"));
        }

        @Test
        void andBindsTighterThanOrOnTheLeft() {
            assertEquals(
                    or(and(term("java"), term("search")), term("engin")),
                    parser.parse("java AND search OR engine"));
        }

        @Test
        void andBindsTighterThanSpace() {
            assertEquals(
                    or(term("java"), and(term("search"), term("engin"))),
                    parser.parse("java search AND engine"));
        }

        @Test
        void notBindsTighterThanOr() {
            assertEquals(
                    or(term("java"), not(term("search"), term("python"))),
                    parser.parse("java OR search NOT python"));
        }

        @Test
        void andThenNotGroupFromTheLeft() {
            assertEquals(
                    not(and(term("java"), term("search")), term("python")),
                    parser.parse("java AND search NOT python"));
        }

        @Test
        void notThenAndGroupFromTheLeft() {
            assertEquals(
                    and(not(term("java"), term("python")), term("search")),
                    parser.parse("java NOT python AND search"));
        }

        @Test
        void orAndOrSplitIntoThreeParts() {
            assertEquals(
                    or(or(term("java"), and(term("search"), term("engin"))), term("python")),
                    parser.parse("java OR search AND engine OR python"));
        }
    }

    @Nested
    class Parentheses {

        @Test
        void groupOnTheLeft() {
            assertEquals(
                    and(or(term("java"), term("kotlin")), term("test")),
                    parser.parse("(java OR kotlin) AND test"));
        }

        @Test
        void groupOnTheRight() {
            assertEquals(
                    and(term("test"), or(term("java"), term("kotlin"))),
                    parser.parse("test AND (java OR kotlin)"));
        }

        @Test
        void groupWithSpaceInside() {
            assertEquals(
                    and(or(term("java"), term("kotlin")), term("test")),
                    parser.parse("(java kotlin) AND test"));
        }

        @Test
        void groupAfterNot() {
            assertEquals(
                    not(term("java"), or(term("python"), term("kotlin"))),
                    parser.parse("java NOT (python OR kotlin)"));
        }

        @Test
        void extraParenthesesChangeNothing() {
            assertEquals(term("java"), parser.parse("((java))"));
        }

        @Test
        void nestedGroups() {
            assertEquals(
                    not(or(term("java"), and(term("search"), term("engin"))), term("python")),
                    parser.parse("(java OR (search AND engine)) NOT python"));
        }

        @Test
        void groupNextToTermMeansOr() {
            assertEquals(or(term("java"), term("search")), parser.parse("java (search)"));
        }
    }

    @Nested
    class Phrases {

        @Test
        void twoWordPhrase() {
            assertEquals(phrase(at("invert", 0), at("index", 1)), parser.parse("\"inverted index\""));
        }

        @Test
        void phraseKeepsPositionsOfDroppedStopwords() {
            assertEquals(phrase(at("state", 0), at("art", 3)), parser.parse("\"state of the art\""));
        }

        @Test
        void phraseIsLowercased() {
            assertEquals(phrase(at("invert", 0), at("index", 1)), parser.parse("\"INVERTED Index\""));
        }

        @Test
        void oneWordPhraseIsJustATerm() {
            assertEquals(term("java"), parser.parse("\"java\""));
        }

        @Test
        void operatorsInsidePhraseAreWords() {
            assertEquals(phrase(at("cat", 0), at("dog", 2)), parser.parse("\"cats AND dogs\""));
        }

        @Test
        void phraseOrTerm() {
            assertEquals(
                    or(term("java"), phrase(at("invert", 0), at("index", 1))),
                    parser.parse("java \"inverted index\""));
        }

        @Test
        void phraseAndTerm() {
            assertEquals(
                    and(phrase(at("invert", 0), at("index", 1)), term("java")),
                    parser.parse("\"inverted index\" AND java"));
        }

        @Test
        void phraseInsideGroup() {
            assertEquals(
                    and(term("java"), or(term("search"), phrase(at("invert", 0), at("index", 1)))),
                    parser.parse("java AND (search OR \"inverted index\")"));
        }
    }

    @Nested
    class LowercaseOperators {

        @Test
        void lowercaseAndIsAStopword() {
            assertEquals(or(term("java"), term("search")), parser.parse("java and search"));
        }

        @Test
        void lowercaseOrIsAStopword() {
            assertEquals(or(term("java"), term("search")), parser.parse("java or search"));
        }

        @Test
        void lowercaseNotIsAStopword() {
            assertEquals(or(term("java"), term("python")), parser.parse("java not python"));
        }

        @Test
        void mixedCaseAndIsAStopword() {
            assertEquals(or(term("java"), term("search")), parser.parse("java And search"));
        }
    }

    @Nested
    class Stopwords {

        @Test
        void onlyStopwordGivesNothing() {
            assertNull(parser.parse("the"));
        }

        @Test
        void stopwordBetweenTermsIsDropped() {
            assertEquals(or(term("java"), term("search")), parser.parse("java the search"));
        }

        @Test
        void stopwordOnTheLeftOfAnd() {
            assertEquals(term("java"), parser.parse("the AND java"));
        }

        @Test
        void stopwordOnTheRightOfAnd() {
            assertEquals(term("java"), parser.parse("java AND the"));
        }

        @Test
        void stopwordOnTheRightOfNot() {
            assertEquals(term("java"), parser.parse("java NOT the"));
        }

        @Test
        void phraseOfOnlyStopwordsGivesNothing() {
            assertNull(parser.parse("\"of the\""));
        }
    }

    @Nested
    class BadInput {

        @Test
        void emptyQuery() {
            assertNull(parser.parse(""));
        }

        @Test
        void onlySpaces() {
            assertNull(parser.parse("    "));
        }

        @Test
        void onlyPunctuation() {
            assertNull(parser.parse("!!"));
        }

        @Test
        void onlyOperators() {
            assertNull(parser.parse("AND OR NOT"));
        }

        @Test
        void operatorAtTheEnd() {
            assertEquals(term("java"), parser.parse("java AND"));
        }

        @Test
        void operatorAtTheStart() {
            assertEquals(term("java"), parser.parse("AND java"));
        }

        @Test
        void orAtTheEnd() {
            assertEquals(term("java"), parser.parse("java OR"));
        }

        @Test
        void doubleAnd() {
            assertEquals(and(term("java"), term("search")), parser.parse("java AND AND search"));
        }

        @Test
        void doubleOr() {
            assertEquals(or(term("java"), term("search")), parser.parse("java OR OR search"));
        }

        @Test
        void unclosedQuote() {
            assertEquals(
                    or(term("java"), phrase(at("invert", 0), at("index", 1))),
                    parser.parse("java \"inverted index"));
        }

        @Test
        void emptyQuotes() {
            assertNull(parser.parse("\"\""));
        }

        @Test
        void unclosedParenthesis() {
            assertEquals(or(term("java"), term("search")), parser.parse("(java OR search"));
        }

        @Test
        void extraClosingParenthesis() {
            assertEquals(and(term("java"), term("search")), parser.parse("java) AND search"));
        }

        @Test
        void onlyParentheses() {
            assertNull(parser.parse("()"));
        }

        @Test
        void emptyGroupIsDropped() {
            assertEquals(term("java"), parser.parse("java AND ()"));
        }
    }
}
*/
