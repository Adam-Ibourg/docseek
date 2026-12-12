package docseek.query;

import java.util.Set;

import docseek.index.InvertedIndex;

public interface  QueryNode {

    Set<Integer> interpret(InvertedIndex index);


}
