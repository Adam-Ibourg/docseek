package docseek.analysis;

import java.util.ArrayList;
import java.util.Set;
import java.util.List;

public class StopwordFilter {

    private final Set<String> stopwords;

    public StopwordFilter() {
        stopwords = Set.of("a", "an", "and", "are", "as", "at", "be", "but", "by",
                "for", "if", "in", "into", "is", "it",
                "no", "not", "of", "on", "or", "such",
                "that", "the", "their", "then", "there", "these",
                "they", "this", "to", "was", "will", "with");
    }

    public StopwordFilter(Set<String> stopwords) {
        this.stopwords = Set.copyOf(stopwords);
    }

    public List<String> filter(List<String> tokens) {
        List<String> result = new ArrayList<>();
        for (String token: tokens){
            if (!stopwords.contains(token)) result.add(token);
        }
        return result;
    }

    public boolean isStopword(String term) {
        return stopwords.contains(term);
    }

}
