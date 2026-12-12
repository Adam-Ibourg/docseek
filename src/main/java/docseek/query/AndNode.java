package docseek.query;

import java.util.HashSet;
import java.util.Set;

import docseek.index.InvertedIndex;
import docseek.model.Document;

public record AndNode(QueryNode left, QueryNode right) implements QueryNode {

    @Override
    public Set<Document> interpret(InvertedIndex index) {
        Set<Document> result = new HashSet<>(left.interpret(index));

        result.retainAll(right.interpret(index));
        return result;
    }
}
