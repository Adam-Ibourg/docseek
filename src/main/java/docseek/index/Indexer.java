package docseek.index;

import docseek.model.Document;
import docseek.analysis.Tokenizer;
import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

public class Indexer {

    private final Tokenizer tokenizer;
    private final InvertedIndex index;

    public Indexer(Tokenizer tokenizer, InvertedIndex index) {
        this.tokenizer = tokenizer;
        this.index = index;
    }

    public void index(Document document) {
        List<String> tokens = tokenizer.tokenize(document.text());
        Map<String, Long> counts = tokens.stream()
                .collect(Collectors.groupingBy(t -> t, Collectors.counting()));
        for (final var entry: counts.entrySet()){
            index.add(entry.getKey(),entry.getValue(), document);
        }
    }

    public void indexAll(Collection<Document> documents) {
        for (Document d: documents){
            index(d);
        }
    }
}