package docseek.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class TokenTest {

    @Test
    void storesTermAndPosition() {
        Token t = new Token("java", 3);

        assertEquals("java", t.term());
        assertEquals(3, t.position());
    }

    @Test
    void rejectsNullTerm() {
        assertThrows(NullPointerException.class, () -> new Token(null, 0));
    }
}