package docseek.rank;

import java.util.List;
import java.util.Locale;

public record ScoreNode(String label, double value, List<ScoreBreakdown> children) implements ScoreBreakdown {

    static ScoreNode of(String name, double value, List<ScoreBreakdown> children) {
        String label = String.format(Locale.ROOT, "%s = %.2f", name, value);
        return new ScoreNode(label, value, children);
    }

    static ScoreNode of(String name, double value) {
        return of(name, value, List.of());
    }
}