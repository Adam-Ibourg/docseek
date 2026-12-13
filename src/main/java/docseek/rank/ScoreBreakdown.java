package docseek.rank;

import java.util.List;

// A tree that explains a score: each node is one value and the parts behind it
public interface ScoreBreakdown {
    double value();
    String label();
    List<ScoreBreakdown> children();
}