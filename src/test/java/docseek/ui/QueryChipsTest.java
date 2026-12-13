package docseek.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import javafx.scene.control.IndexRange;
import org.junit.jupiter.api.Test;
import org.reactfx.util.Either;

class QueryChipsTest {

    @Test
    void operatorWithASpaceBecomesAChip() {
        assertEquals(List.of(new IndexRange(5, 8)), QueryChips.chipRanges("java AND "));
    }

    @Test
    void operatorStillBeingTypedStaysText() {
        assertTrue(QueryChips.chipRanges("java AND").isEmpty());
        assertTrue(QueryChips.chipRanges("java AN ").isEmpty());
    }

    @Test
    void operatorInsideQuotesStaysText() {
        assertTrue(QueryChips.chipRanges("\"rock AND roll\" ").isEmpty());
    }

    @Test
    void lowercaseIsAWordNotAnOperator() {
        assertTrue(QueryChips.chipRanges("java and ").isEmpty());
    }

    @Test
    void queryTurnsChipsBackIntoWords() {
        List<Either<String, Operator>> segments = List.of(
                Either.left("java "), Either.right(new Operator("AND")), Either.left(" \"inverted index\""));
        assertEquals("java AND \"inverted index\"", QueryChips.toQuery(segments));
    }
}
