package docseek.index;

import docseek.model.Document;
import docseek.analysis.Tokenizer;
import docseek.model.Posting;

import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

public class Indexer {

    private final Tokenizer tokenizer;
    private final InvertedIndex index;

    public Indexer(Tokenizer tokenizer, InvertedIndex index) {
        this.tokenizer = tokenizer;
        this.index = index;
    }

    public void index(Document document) {
        List<String> tokens = tokenizer.tokenize(document.text());
        Map<String,Posting> postings = IntStream.range(0, tokens.size())
                .boxed()
                .collect(Collectors.groupingBy(tokens::get))
                .entrySet() // term -> [0,2,...
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey,e->new Posting(document,e.getValue())));


        for (final var entry: postings.entrySet()){
            index.add(entry.getKey(),entry.getValue());
        }
    }

    public void indexAll(Collection<Document> documents) {
        for (Document d: documents){
            index(d);
        }
    }
}