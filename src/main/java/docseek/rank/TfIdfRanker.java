package docseek.rank;

import docseek.index.InvertedIndex;
import docseek.model.Document;

import java.util.List;

public class TfIdfRanker implements Ranker {

    private final InvertedIndex index;

    public TfIdfRanker(InvertedIndex index) {
        this.index = index;
    }

    @Override
    public double score(List<String> terms, Document document) {
        long n = index.docCount();
        double score = 0.0;

        for (String term : terms) {
            long df = index.get(term).size();
            if (df == 0) continue;

            double idf = Math.log10((double) n / df);
            score += index.termFrequency(term, document) * idf;
        }
        return score;
    }
}
