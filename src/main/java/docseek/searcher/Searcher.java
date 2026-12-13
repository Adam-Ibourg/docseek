package docseek.searcher;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import docseek.analysis.Analyzer;
import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Result;
import docseek.query.QueryNode;
import docseek.query.QueryParser;
import docseek.rank.Ranker;

public class Searcher {

    private final InvertedIndex index;
    private final Ranker ranker;
    private final QueryParser parser;

    public Searcher(Analyzer analyzer, InvertedIndex index, Ranker ranker) {

        this.index = index;
        this.ranker = ranker;
        this.parser = new QueryParser(analyzer);
    }

    public List<Result> search(String query) {

        QueryNode queryNode = parser.parse(query);
        if (queryNode == null) {
            return List.of();
        }

        Set<Document> candidates = queryNode.interpret(index);
        List<String> terms = List.copyOf(queryNode.positiveTerms());
        return candidates.stream()
                .map(doc -> new Result(doc, ranker.score(terms, doc)))
                .sorted(Comparator.comparingDouble(Result::getScore).reversed()
                        .thenComparing(r -> r.getDocument().path()))
                .toList();
    }

    // the analyzed words a document is scored on, words after NOT are left out
    public List<String> queryTerms(String query) {
        QueryNode queryNode = parser.parse(query);   // throws QuerySyntaxException on bad syntax
        if (queryNode == null) {                     // blank query or only stopwords
            return List.of();
        }
        return List.copyOf(queryNode.positiveTerms());
    }
}
