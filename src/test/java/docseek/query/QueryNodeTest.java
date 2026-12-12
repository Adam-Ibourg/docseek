package docseek.query;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.analysis.TestAnalyzers;
import docseek.index.Indexer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Token;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class QueryNodeTest {

    // terms after analysis are in the comments, with their positions
    private final Document d1 = new Document(1, "d1.txt", "java search engine");       // java@0 search@1 engin@2
    private final Document d2 = new Document(2, "d2.txt", "java python");              // java@0 python@1
    private final Document d3 = new Document(3, "d3.txt", "python search");            // python@0 search@1
    private final Document d4 = new Document(4, "d4.txt", "state of the art");         // state@0 art@3
    private final Document d5 = new Document(5, "d5.txt", "art of the state");         // art@0 state@3
    private final Document d6 = new Document(6, "d6.txt", "java java");                // java@0 java@1
    private final Document d7 = new Document(7, "d7.txt", "index search index java");  // index@0 search@1 index@2 java@3

    private InvertedIndex index;

    @BeforeEach
    void setUp() {
        index = new InvertedIndex();
        new Indexer(TestAnalyzers.standard(), index).indexAll(List.of(d1, d2, d3, d4, d5, d6, d7));
    }

    private static QueryNode term(String term) {
        return new TermNode(term);
    }

    private static QueryNode phrase(Token... tokens) {
        return new PhraseNode(List.of(tokens));
    }

    private static Token at(String term, int position) {
        return new Token(term, position);
    }

    @Nested
    class Term {

        @Test
        void findsAllDocumentsWithTheTerm() {
            assertEquals(Set.of(d1, d2, d6, d7), term("java").interpret(index));
        }

        @Test
        void unknownTermGivesNothing() {
            assertTrue(term("kotlin").interpret(index).isEmpty());
        }
    }

    @Nested
    class And {

        @Test
        void keepsDocumentsWithBothTerms() {
            assertEquals(Set.of(d2), new AndNode(term("java"), term("python")).interpret(index));
        }

        @Test
        void noCommonDocumentGivesNothing() {
            assertTrue(new AndNode(term("state"), term("python")).interpret(index).isEmpty());
        }

        @Test
        void worksWhenOneSideFindsNothing() {
            QueryNode noMatch = phrase(at("java", 0), at("kotlin", 1));
            assertTrue(new AndNode(noMatch, term("java")).interpret(index).isEmpty());
        }
    }

    @Nested
    class Or {

        @Test
        void keepsDocumentsWithEitherTerm() {
            assertEquals(Set.of(d2, d3, d4, d5), new OrNode(term("python"), term("state")).interpret(index));
        }

        @Test
        void worksWhenOneSideFindsNothing() {
            QueryNode noMatch = phrase(at("java", 0), at("kotlin", 1));
            assertEquals(Set.of(d2, d3), new OrNode(noMatch, term("python")).interpret(index));
        }
    }

    @Nested
    class Not {

        @Test
        void notAloneGivesAllOtherDocuments() {
            assertEquals(Set.of(d1, d4, d5, d6, d7), new NotNode(term("python")).interpret(index));
        }

        @Test
        void notUnknownTermGivesEverything() {
            assertEquals(Set.of(d1, d2, d3, d4, d5, d6, d7), new NotNode(term("kotlin")).interpret(index));
        }

        @Test
        void andNotRemovesDocuments() {
            assertEquals(
                    Set.of(d1, d6, d7),
                    new AndNode(term("java"), new NotNode(term("python"))).interpret(index));
        }

        @Test
        void doesNotChangeTheIndex() {
            new NotNode(term("python")).interpret(index);
            assertEquals(7, index.allDocuments().size());
        }
    }

    @Nested
    class Phrase {

        @Test
        void wordsNextToEachOther() {
            assertEquals(Set.of(d1), phrase(at("java", 0), at("search", 1)).interpret(index));
        }

        @Test
        void wrongOrderGivesNothing() {
            assertTrue(phrase(at("search", 0), at("java", 1)).interpret(index).isEmpty());
        }

        @Test
        void wordsTooFarApartGiveNothing() {
            assertTrue(phrase(at("java", 0), at("engin", 1)).interpret(index).isEmpty());
        }

        @Test
        void gapInThePhraseMatchesTheSameGap() {
            assertEquals(Set.of(d1), phrase(at("java", 0), at("engin", 2)).interpret(index));
        }

        @Test
        void stopwordGapKeepsTheOrder() {
            assertEquals(Set.of(d4), phrase(at("state", 0), at("art", 3)).interpret(index));
        }

        @Test
        void repeatedWord() {
            assertEquals(Set.of(d6), phrase(at("java", 0), at("java", 1)).interpret(index));
        }

        @Test
        void matchLaterInTheDocument() {
            // the first "index" is followed by "search", the second one by "java"
            assertEquals(Set.of(d7), phrase(at("index", 0), at("java", 1)).interpret(index));
        }

        @Test
        void wordMissingFromTheIndexGivesNothing() {
            assertTrue(phrase(at("java", 0), at("kotlin", 1)).interpret(index).isEmpty());
        }

        @Test
        void threeWords() {
            assertEquals(Set.of(d1), phrase(at("java", 0), at("search", 1), at("engin", 2)).interpret(index));
        }
    }

    @Nested
    class Tree {

        @Test
        void groupedQuery() {
            // (java OR python) AND search
            QueryNode tree = new AndNode(new OrNode(term("java"), term("python")), term("search"));
            assertEquals(Set.of(d1, d3, d7), tree.interpret(index));
        }

        @Test
        void sameResultWhenRunTwice() {
            QueryNode tree = new OrNode(new AndNode(term("java"), term("search")), new NotNode(term("java")));
            assertEquals(tree.interpret(index), tree.interpret(index));
        }
    }
}
