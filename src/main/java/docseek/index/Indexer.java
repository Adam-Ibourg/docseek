package docseek.index;

import docseek.model.Document;
import docseek.analysis.Analyzer;
import docseek.model.Posting;
import docseek.model.Token;

import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

public class Indexer {

    private final Analyzer analyzer;
    private final InvertedIndex index;

    public Indexer(Analyzer analyzer, InvertedIndex index) {
        this.analyzer = analyzer;
        this.index = index;
    }

    public void index(Document document) {
        index.remove(document);
        index.addDocument(document);
        Map<String, List<Integer>> positions = analyzer.analyze(document.text())
                .stream()
                .collect(Collectors.groupingBy(
                        Token::term,
                        Collectors.mapping(Token::position, Collectors.toList())));

        positions.forEach((term, list) ->
                index.add(term, new Posting(document, list)));
    }

    public void indexAll(Collection<Document> documents) {
        for (Document d: documents){
            index(d);
        }
    }
}