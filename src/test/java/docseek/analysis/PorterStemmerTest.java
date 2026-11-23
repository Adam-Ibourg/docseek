package docseek.analysis;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvFileSource;

class PorterStemmerTest {

    private PorterStemmer stemmer;

    @BeforeEach
    void setUp() {
        stemmer = new PorterStemmer();
    }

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

    @ParameterizedTest
    @CsvFileSource(resources = "/porter/vocabulary.csv")
    void stemsPorterVocabulary(String word, String stem) {
        assertEquals(stem, stemmer.stem(word));
    }
}