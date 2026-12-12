package docseek.searcher;

import docseek.analysis.Analyzer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;
import docseek.model.Result;
import docseek.rank.Ranker;
import docseek.model.Token;

import java.util.*;
import java.util.stream.Collectors;

public class Searcher {
    private final Analyzer analyzer;
    private final InvertedIndex index;
    private final Ranker ranker;

    public Searcher(Analyzer analyzer, InvertedIndex index, Ranker ranker) {
        this.analyzer = analyzer;
        this.index = index;
        this.ranker = ranker;
    }

    public List<Result> search(String query) {
        List<String> terms = analyzer.analyze(query).stream().map(Token::term).distinct().toList();
        if (terms.isEmpty()) return Collections.emptyList();

        Set<Document> matches = new HashSet<>();
        for (String term : terms) {
            matches.addAll(index.get(term).stream().map(Posting::getDocument).collect(Collectors.toSet()));
        }

        return matches.stream()
                .map(doc -> new Result(doc, ranker.score(terms, doc)))
                .sorted()
                .toList();
    }
}
