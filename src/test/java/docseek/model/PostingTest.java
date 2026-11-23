package docseek.model;

import static org.junit.jupiter.api.Assertions.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class PostingTest {

    private final Document d1 = new Document(1, "a.txt", "java index java");

    @Test
    void storesDocumentAndPositions() {
        Posting p = new Posting(d1, List.of(0, 2));

        assertEquals(d1, p.getDocument());
        assertEquals(List.of(0, 2), p.getPositions());
    }

    @Test
    void tfIsTheNumberOfPositions() {
        assertEquals(2, new Posting(d1, List.of(0, 2)).tf());
        assertEquals(1, new Posting(d1, List.of(1)).tf());
    }


    @Test
    void positionsCannotBeModifiedFromOutside() {
        Posting p = new Posting(d1, List.of(0, 2));
        //noinspection DataFlowIssue
        assertThrows(UnsupportedOperationException.class, () -> p.getPositions().add(5));
    }

    @Test
    void changingTheOriginalListDoesNotChangeThePosting() {
        List<Integer> positions = new ArrayList<>(List.of(0, 2));
        Posting p = new Posting(d1, positions);

        positions.add(5);

        assertEquals(List.of(0, 2), p.getPositions());
    }

    @Test
    void rejectsNullDocument() {
        assertThrows(NullPointerException.class, () -> new Posting(null, List.of(0)));
    }
}
