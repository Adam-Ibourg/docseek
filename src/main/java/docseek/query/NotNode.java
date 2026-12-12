package docseek.query;

import java.util.HashSet;
import java.util.Set;

import docseek.index.InvertedIndex;
import docseek.model.Document;

public record NotNode(QueryNode child) implements QueryNode {

    @Override
    public Set<Document> interpret(InvertedIndex index) {
        Set<Document> docs = new HashSet<>(index.allDocuments());
        docs.removeAll(child.interpret(index));
        return docs;
    }
}
