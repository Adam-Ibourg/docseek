package docseek.analysis;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;
import org.junit.jupiter.params.provider.CsvSource;

class PorterStemmerTest {

    private PorterStemmer stemmer;

    @BeforeEach
    void setUp() {
        stemmer = new PorterStemmer();
    }

    // tests over some words
    @Test
    void stemsCaresses() {
        assertEquals("caress", stemmer.stem("caresses"));
    }

    @Test
    void stemsPonies() {
        assertEquals("poni", stemmer.stem("ponies"));
    }

    @Test
    void stemsTies() {
        assertEquals("ti", stemmer.stem("ties"));
    }

    @Test
    void keepsCaress() {
        assertEquals("caress", stemmer.stem("caress"));
    }

    @Test
    void stemsCats() {
        assertEquals("cat", stemmer.stem("cats"));
    }

    // first phase of porter's algorithm tests
    @ParameterizedTest
    @CsvSource({
            "caresses, caress",
            "ponies, poni",
            "ties, ti",
            "caress, caress",
            "cats, cat",
            "hop, hop"
    })
    void step1aHandlesPlurals(String word, String expected) {
        assertEquals(expected, stemmer.step1a(word));
    }

    @ParameterizedTest
    @CsvSource({
            "agreed, agree",
            "feed, feed",
            "plastered, plaster",
            "bled, bled",
            "motoring, motor",
            "sing, sing"
    })
    void step1bRemovesEdAndIng(String word, String expected) {
        assertEquals(expected, stemmer.step1b(word));
    }

    @ParameterizedTest
    @CsvSource({
            "conflated, conflate",
            "troubled, trouble",
            "sized, size",
            "hopping, hop",
            "falling, fall",
            "hissing, hiss",
            "fizzed, fizz",
            "filing, file",
            "failing, fail"
    })
    void step1bCleansUpAfterRemoval(String word, String expected) {
        assertEquals(expected, stemmer.step1b(word));
    }

    @ParameterizedTest
    @CsvSource({
            "happy, happi",
            "sky, sky"
    })
    void step1cReplacesYWithI(String word, String expected) {
        assertEquals(expected, stemmer.step1c(word));
    }

    // the official test vocabulary from Martin Porter's site
    @ParameterizedTest
    @CsvFileSource(resources = "/porter/vocabulary.csv")
    void stemsPorterVocabulary(String word, String stem) {
        assertEquals(stem, stemmer.stem(word));
    }
}