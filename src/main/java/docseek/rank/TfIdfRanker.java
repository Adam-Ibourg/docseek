package docseek.rank;

import docseek.index.InvertedIndex;
import docseek.model.Document;

import java.util.ArrayList;
import java.util.List;

public class TfIdfRanker implements Ranker {

    private final InvertedIndex index;

    public TfIdfRanker(InvertedIndex index) {
        this.index = index;
    }

    public double score(List<String> terms, Document document) {
        double total = 0;
        for (String term : terms) {
            total += termScore(term, document);
        }
        return total;
    }

    public ScoreBreakdown explain(List<String> terms, Document d) {
        List<ScoreBreakdown> nodes = new ArrayList<>();
        for (String term : terms) {
            double value = termScore(term, d);
            List<ScoreBreakdown> parts = value == 0 ? List.of() : List.of(
                    ScoreNode.of("tf(" + term + ")", index.termFrequency(term, d)),
                    ScoreNode.of("idf(" + term + ")", idf(term)));
            nodes.add(ScoreNode.of(term, value, parts));
        }
        return ScoreNode.of("score", score(terms, d), nodes);
    }

    private double termScore(String term, Document d) {
        long tf = index.termFrequency(term, d);
        return tf == 0 ? 0 : tf * idf(term);
    }

    private double idf(String term) {
        long df = index.docFrequency(term);
        return df == 0 ? 0 : Math.log10((double) index.docCount() / df);
    }
}
