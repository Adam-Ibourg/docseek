package docseek.searcher;

import docseek.analysis.Tokenizer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;
import docseek.model.Result;
import docseek.rank.Ranker;

import java.util.*;
import java.util.stream.Collectors;

public class Searcher {
    private final Tokenizer tokenizer;
    private final InvertedIndex index;
    private final Ranker ranker;

    public Searcher(Tokenizer tokenizer, InvertedIndex index, Ranker ranker) {
        this.tokenizer = tokenizer;
        this.index = index;
        this.ranker = ranker;
    }

    public List<Result> search(String query) {
        List<String> terms = tokenizer.tokenize(query).stream().distinct().toList();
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
