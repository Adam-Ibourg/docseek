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


    // the official test vocabulary from Martin Porter's site
    @ParameterizedTest
    @CsvFileSource(resources = "/porter/vocabulary.csv")
    void stemsPorterVocabulary(String word, String stem) {
        assertEquals(stem, stemmer.stem(word));
    }
}