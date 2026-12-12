package docseek.query;

import java.util.HashSet;
import java.util.Set;

import docseek.index.InvertedIndex;
import docseek.model.Document;

public record OrNode(QueryNode left, QueryNode right) implements QueryNode {

    @Override
    public Set<Document> interpret(InvertedIndex index) {
        Set<Document> result = new HashSet<>(left.interpret(index));
        result.addAll(right.interpret(index));
        return result;
    }

    @Override
    public Set<String> positiveTerms() {
        Set<String> terms = new HashSet<>(left.positiveTerms());
        terms.addAll(right.positiveTerms());
        return terms;
    }
}
