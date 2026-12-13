package docseek.rank;

import docseek.index.InvertedIndex;
import docseek.model.Document;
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

        double lengthNorm = 1 - b + b * index.docLength(d) / index.averageDocLength();
        return idf(term) * tf * (k1 + 1) / (tf + k1 * lengthNorm);
    }

    private double idf(String term) {
        long n = index.docCount();
        long df = index.docFrequency(term);
        return Math.log(1 + (n - df + 0.5) / (df + 0.5));
    }
}