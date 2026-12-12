package docseek.query;

import java.util.Set;

import docseek.index.InvertedIndex;
import docseek.model.Document;

public interface  QueryNode {

    Set<Document> interpret(InvertedIndex index);

    Set<String> positiveTerms();



}
