package docseek.rank;

import docseek.index.InvertedIndex;
import docseek.model.Document;

import java.util.ArrayList;
import java.util.List;

public class BM25Ranker implements Ranker {

    private final InvertedIndex index;
    private final double k1;
    private final double b;

    public BM25Ranker(InvertedIndex index, double k1, double b) {
        this.index = index;
        this.k1 = k1;
        this.b = b;
    }

    public double score(List<String> terms, Document d) {
        double total = 0;
        for (String term : terms) {
            total += termScore(term, d);
        }
        return total;
    }

    private double termScore(String term, Document d) {
        double tf = index.termFrequency(term, d);
        if (tf == 0) return 0;

        return idf(term) * tf * (k1 + 1) / (tf + k1 * lengthNorm(d));
    }

    private double idf(String term) {
        long n = index.docCount();
        long df = index.docFrequency(term);
        return Math.log(1 + (n - df + 0.5) / (df + 0.5));
    }

    public ScoreBreakdown explain(List<String> terms, Document d) {
        List<ScoreBreakdown> nodes = new ArrayList<>();
        for (String term : terms) {
            double value = termScore(term, d);
            List<ScoreBreakdown> parts = value == 0 ? List.of() : List.of(
                    ScoreNode.of("tf(" + term + ")", index.termFrequency(term, d)),
                    ScoreNode.of("idf(" + term + ")", idf(term)),
                    ScoreNode.of("lengthNorm", lengthNorm(d)));
            nodes.add(ScoreNode.of(term, value, parts));
        }
        return ScoreNode.of("score", score(terms, d), nodes);
    }

    private double lengthNorm(Document d) {
        return 1 - b + b * index.docLength(d) / index.averageDocLength();
    }
}