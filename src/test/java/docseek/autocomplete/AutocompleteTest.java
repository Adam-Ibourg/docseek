package docseek.autocomplete;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import docseek.model.Document;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AutocompleteTest {

    // word counts over all documents:
    // java 3, index 3, computers 2, and 1 for every other word
    private final List<Document> documents = List.of(
            new Document(1, "a.txt", "Java index index indexing"),
            new Document(2, "b.txt", "java inverted index"),
            new Document(3, "c.txt", "Indexer for java search"),
            new Document(4, "d.txt", "the thread and the threads"),
            new Document(5, "e.txt", "independent infinite information input insert"),
            new Document(6, "f.txt", "computers computing computers"));

    private Autocomplete autocomplete;

    @BeforeEach
    void setUp() {
        autocomplete = new Autocomplete();
        for (Document d : documents) {
            autocomplete.add(d);
        }
    }

    // prefix lookup

    @Test
    void suggestsWordsStartingWithThePrefix() {
        assertEquals(List.of("index", "independent", "indexer", "indexing"), autocomplete.suggest("ind"));
    }

    @Test
    void wholeWordIsAlsoSuggested() {
        assertEquals(List.of("search"), autocomplete.suggest("search"));
    }

    @Test
    void oneLetterPrefix() {
        assertEquals(List.of("java"), autocomplete.suggest("j"));
    }

    @Test
    void noMatchGivesNothing() {
        assertTrue(autocomplete.suggest("xyz").isEmpty());
    }

    @Test
    void prefixLongerThanAnyWordGivesNothing() {
        assertTrue(autocomplete.suggest("indexingly").isEmpty());
    }

    @Test
    void prefixAfterTheLastWordInTheListGivesNothing() {
        assertTrue(autocomplete.suggest("zz").isEmpty());
    }

    @Test
    void prefixBeforeTheFirstWordInTheListGivesNothing() {
        assertTrue(autocomplete.suggest("aaa").isEmpty());
    }

    // ordering

    @Test
    void mostFrequentWordComesFirst() {
        assertEquals("index", autocomplete.suggest("i").get(0));
    }

    @Test
    void countsWordsInAllDocuments() {
        assertEquals(List.of("computers", "computing"), autocomplete.suggest("comp"));
    }

    @Test
    void equalCountsAreInAlphabeticalOrder() {
        assertEquals(List.of("thread", "threads"), autocomplete.suggest("thr"));
    }

    @Test
    void atMostFiveSuggestions() {
        assertEquals(
                List.of("index", "independent", "indexer", "indexing", "infinite"),
                autocomplete.suggest("in"));
    }

    // words in the list

    @Test
    void wordsAreNotStemmed() {
        assertTrue(autocomplete.suggest("comput").contains("computers"));
        assertFalse(autocomplete.suggest("comput").contains("comput"));
    }

    @Test
    void stopwordsAreNotSuggested() {
        assertEquals(List.of("thread", "threads"), autocomplete.suggest("th"));
    }

    @Test
    void sameWordWithDifferentCaseIsOneWord() {
        assertEquals(List.of("java"), autocomplete.suggest("jav"));
    }

    // only the last word is completed

    @Test
    void completesOnlyTheLastWord() {
        assertEquals(
                List.of("java index", "java independent", "java indexer", "java indexing"),
                autocomplete.suggest("java ind"));
    }

    @Test
    void keepsTheStartOfTheQueryAsTyped() {
        assertEquals(List.of("Java AND search"), autocomplete.suggest("Java AND sea"));
    }

    @Test
    void caseOfTheLastWordIsIgnored() {
        assertEquals(List.of("JaVa search"), autocomplete.suggest("JaVa SEA"));
    }

    @Test
    void completesAfterAParenthesis() {
        assertEquals(List.of("(java"), autocomplete.suggest("(jav"));
    }

    @Test
    void completesAfterAQuote() {
        assertEquals(List.of("\"inverted"), autocomplete.suggest("\"inv"));
    }

    @Test
    void completesAfterADash() {
        assertEquals(
                List.of("java-index", "java-independent", "java-indexer", "java-indexing"),
                autocomplete.suggest("java-ind"));
    }

    @Test
    void punctuationAtTheEndGivesNothing() {
        assertTrue(autocomplete.suggest("jav!").isEmpty());
        assertTrue(autocomplete.suggest("java)").isEmpty());
    }

    @Test
    void spaceAtTheEndGivesNothing() {
        assertTrue(autocomplete.suggest("java ").isEmpty());
    }

    // empty input

    @Test
    void emptyTextGivesNothing() {
        assertTrue(autocomplete.suggest("").isEmpty());
    }

    @Test
    void blankTextGivesNothing() {
        assertTrue(autocomplete.suggest("   ").isEmpty());
    }

    @Test
    void nullTextGivesNothing() {
        assertTrue(autocomplete.suggest(null).isEmpty());
    }

    @Test
    void noDocumentsGivesNothing() {
        assertTrue(new Autocomplete().suggest("java").isEmpty());
    }

    // add and remove

    @Test
    void addedDocumentIsSuggested() {
        autocomplete.add(new Document(7, "g.txt", "kotlin"));

        assertEquals(List.of("kotlin"), autocomplete.suggest("kot"));
    }

    @Test
    void removeLowersTheCounts() {
        autocomplete.remove(Path.of("a.txt"));    // java 3 -> 2, index 3 -> 1

        assertEquals(List.of("java"), autocomplete.suggest("jav"));
        assertEquals(List.of("independent", "index", "indexer"), autocomplete.suggest("ind"));
    }

    @Test
    void wordAtZeroIsNotSuggested() {
        autocomplete.remove(Path.of("a.txt"));    // indexing was only in a.txt

        assertFalse(autocomplete.suggest("ind").contains("indexing"));
    }

    @Test
    void removeWorksWithAnotherWayOfWritingThePath() {
        autocomplete.remove(Path.of("./x/../a.txt"));

        assertFalse(autocomplete.suggest("ind").contains("indexing"));
    }

    @Test
    void removeUnknownPathChangesNothing() {
        autocomplete.remove(Path.of("unknown.txt"));

        assertEquals(List.of("index", "independent", "indexer", "indexing"), autocomplete.suggest("ind"));
    }

    @Test
    void removingEverythingGivesNothing() {
        for (Document d : documents) {
            autocomplete.remove(d.path());
        }

        assertTrue(autocomplete.suggest("j").isEmpty());
    }

    @Test
    void addingTheSamePathAgainReplacesTheOldText() {
        autocomplete.add(new Document(1, "a.txt", "kotlin"));   // changed file: indexing is gone

        assertFalse(autocomplete.suggest("ind").contains("indexing"));
        assertEquals(List.of("kotlin"), autocomplete.suggest("kot"));
    }
}
