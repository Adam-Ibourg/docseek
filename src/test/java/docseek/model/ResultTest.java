package docseek.model;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ResultTest {

    private final Document d1 = new Document(1, "a.txt", "java");
    private final Document d2 = new Document(2, "b.txt", "search");

    @Test
    void storesDocumentAndScore() {
        Result r = new Result(d1, 0.5);

        assertEquals(d1, r.getDocument());
        assertEquals(0.5, r.getScore());
    }

    @Test
    void resultsWithSameScoreCompareAsEqual() {
        assertEquals(0, new Result(d1, 1.0).compareTo(new Result(d2, 1.0)));
    }

    @Test
    void compareToIsSymmetric() {
        Result low = new Result(d1, 0.2);
        Result high = new Result(d2, 0.9);

        assertNotEquals(0, low.compareTo(high));
        assertEquals(Integer.signum(low.compareTo(high)), -Integer.signum(high.compareTo(low)));
    }
}
