package docseek.query;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    private static QueryNode not(QueryNode child) {
        return new NotNode(child);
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
        void notAlone() {
            assertEquals(not(term("python")), parser.parse("NOT python"));
        }

        @Test
        void betweenTermsMeansAndNot() {
            assertEquals(and(term("java"), not(term("python"))), parser.parse("java NOT python"));
        }

        @Test
        void andNotGivesSameTreeAsNot() {
            assertEquals(parser.parse("java NOT python"), parser.parse("java AND NOT python"));
        }

        @Test
        void chainGroupsFromTheLeft() {
            assertEquals(
                    and(and(term("java"), not(term("python"))), not(term("kotlin"))),
                    parser.parse("java NOT python NOT kotlin"));
        }

        @Test
        void orNot() {
            assertEquals(or(term("java"), not(term("search"))), parser.parse("java OR NOT search"));
        }

        @Test
        void notInsideGroup() {
            assertEquals(or(term("java"), not(term("python"))), parser.parse("java OR (NOT python)"));
        }

        @Test
        void notBeforeGroup() {
            assertEquals(not(or(term("java"), term("search"))), parser.parse("NOT (java OR search)"));
        }

        @Test
        void doubleNotIsKept() {
            assertEquals(not(not(term("java"))), parser.parse("NOT NOT java"));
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
                    or(term("java"), and(term("search"), not(term("python")))),
                    parser.parse("java OR search NOT python"));
        }

        @Test
        void andThenNotGroupFromTheLeft() {
            assertEquals(
                    and(and(term("java"), term("search")), not(term("python"))),
                    parser.parse("java AND search NOT python"));
        }

        @Test
        void notThenAndGroupFromTheLeft() {
            assertEquals(
                    and(and(term("java"), not(term("python"))), term("search")),
                    parser.parse("java NOT python AND search"));
        }

        @Test
        void leadingNotBindsOnlyToNextTerm() {
            assertEquals(and(not(term("java")), term("search")), parser.parse("NOT java AND search"));
        }

        @Test
        void leadingNotThenSpace() {
            assertEquals(or(not(term("java")), term("search")), parser.parse("NOT java search"));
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
                    and(term("java"), not(or(term("python"), term("kotlin")))),
                    parser.parse("java NOT (python OR kotlin)"));
        }

        @Test
        void extraParenthesesChangeNothing() {
            assertEquals(term("java"), parser.parse("((java))"));
        }

        @Test
        void nestedGroups() {
            assertEquals(
                    and(or(term("java"), and(term("search"), term("engin"))), not(term("python"))),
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
        void notOnlyStopwordGivesNothing() {
            assertNull(parser.parse("NOT the"));
        }

        @Test
        void phraseOfOnlyStopwordsGivesNothing() {
            assertNull(parser.parse("\"of the\""));
        }
    }

    @Nested
    class EmptyQueries {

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
        void emptyQuotes() {
            assertNull(parser.parse("\"\""));
        }
    }

    @Nested
    class SyntaxErrors {

        private void assertSyntaxError(String query) {
            assertThrows(QuerySyntaxException.class, () -> parser.parse(query));
        }

        @Test
        void onlyOperators() {
            assertSyntaxError("AND OR NOT");
        }

        @Test
        void notAlone() {
            assertSyntaxError("NOT");
        }

        @Test
        void operatorAtTheEnd() {
            assertSyntaxError("java AND");
        }

        @Test
        void operatorAtTheStart() {
            assertSyntaxError("AND java");
        }

        @Test
        void notAtTheEnd() {
            assertSyntaxError("java NOT");
        }

        @Test
        void orAtTheEnd() {
            assertSyntaxError("java OR");
        }

        @Test
        void orAtTheStart() {
            assertSyntaxError("OR java");
        }

        @Test
        void doubleAnd() {
            assertSyntaxError("java AND AND search");
        }

        @Test
        void doubleOr() {
            assertSyntaxError("java OR OR search");
        }

        @Test
        void andThenOr() {
            assertSyntaxError("java AND OR search");
        }

        @Test
        void unclosedQuote() {
            assertSyntaxError("java \"inverted index");
        }

        @Test
        void unclosedParenthesis() {
            assertSyntaxError("(java OR search");
        }

        @Test
        void openParenthesisAtTheEnd() {
            assertSyntaxError("java (");
        }

        @Test
        void extraClosingParenthesis() {
            assertSyntaxError("java) AND search");
        }

        @Test
        void onlyClosingParenthesis() {
            assertSyntaxError(")");
        }

        @Test
        void onlyParentheses() {
            assertSyntaxError("()");
        }

        @Test
        void emptyGroup() {
            assertSyntaxError("java AND ()");
        }

        @Test
        void errorMessageNamesTheProblem() {
            QuerySyntaxException e = assertThrows(QuerySyntaxException.class, () -> parser.parse("(java"));
            assertEquals("missing )", e.getMessage());
        }
    }
}
