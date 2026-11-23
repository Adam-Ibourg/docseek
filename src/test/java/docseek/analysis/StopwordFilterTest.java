package docseek.analysis;

import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class StopwordFilterTest {

    @Test
    void removesDefaultStopwords() {
        StopwordFilter filter = new StopwordFilter();
        List<String> tokens = List.of("the", "java", "is", "interesting");
        List<String> result = filter.filter(tokens);
        assertEquals(List.of("java", "interesting"), result);
    }

    @Test
    void keepsTokensWhenNoStopwordsArePresent() {
        StopwordFilter filter = new StopwordFilter();
        List<String> tokens = List.of("java", "programming");
        List<String> result = filter.filter(tokens);
        assertEquals(tokens, result);
    }

    @Test
    void usesCustomStopwords() {
        StopwordFilter filter = new StopwordFilter(Set.of("java"));
        List<String> tokens = List.of("java", "python", "java");
        List<String> result = filter.filter(tokens);
        assertEquals(List.of("python"), result);
    }

    @Test
    void doesNotModifyOriginalList() {
        StopwordFilter filter = new StopwordFilter();
        List<String> tokens = List.of("the", "java");
        filter.filter(tokens);
        assertEquals(List.of("the", "java"), tokens);
    }
}
