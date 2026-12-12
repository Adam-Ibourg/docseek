package docseek.query;

import java.util.Set;
import java.util.stream.Collectors;

import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;

public record TermNode(String term) implements QueryNode {

    @Override
    public Set<Document> interpret(InvertedIndex index) {
        return index.get(term).stream()
                .map(Posting::getDocument)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<String> positiveTerms() {
        return Set.of(term);
    }
}
