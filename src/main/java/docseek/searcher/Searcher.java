package docseek.searcher;

import docseek.analysis.Tokenizer;

import docseek.index.InvertedIndex;
import docseek.model.Document;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Searcher {
    private final Tokenizer tokenizer;
    private final InvertedIndex index;
    public Searcher(Tokenizer tokenizer, InvertedIndex index){

        this.tokenizer = tokenizer;
        this.index = index;
    }


    public Set<Document> search(String word){
        List<String> tokens = tokenizer.tokenize(word);
        if (tokens.isEmpty()) return new HashSet<>();
        return index.get(tokens.get(0));
    }
}
