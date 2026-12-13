package docseek.rank;

import docseek.model.Document;

import java.util.List;

public interface Ranker {

    double score(List<String> terms, Document document);

    default ScoreBreakdown explain(List<String> terms, Document d) {
        return ScoreNode.of("score", score(terms, d));
    }
}
