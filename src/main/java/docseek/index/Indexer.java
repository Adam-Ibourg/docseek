package docseek.index;

import docseek.model.Document;
import docseek.analysis.Tokenizer;
import java.util.List;
import java.util.Collection;

public class Indexer {

    private final Tokenizer tokenizer;
    private final InvertedIndex index;

    public Indexer(Tokenizer tokenizer, InvertedIndex index) {
        this.tokenizer = tokenizer;
        this.index = index;
    }

    public void index(Document document) {
        List<String> tokens = tokenizer.tokenize(document.text());

        for (String token: tokens){
            index.add(token, document);
        }
    }

    public void indexAll(Collection<Document> documents) {
        for (Document d: documents){
            index(d);
        }
    }
}