package docseek.engine;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import docseek.analysis.Analyzer;
import docseek.autocomplete.Autocomplete;
import docseek.index.IndexManager;
import docseek.index.IndexStats;
import docseek.index.ProgressListener;
import docseek.model.Document;
import docseek.model.Result;
import docseek.model.Token;
import docseek.rank.Ranker;
import docseek.rank.ScoreBreakdown;
import docseek.searcher.Searcher;
import docseek.snippet.Snippet;
import docseek.snippet.SnippetMaker;

public class SearchEngine {

    private final Analyzer analyzer;
    private final IndexManager manager;
    private final Searcher searcher;
    private volatile Autocomplete autocomplete = new Autocomplete();
    private final SnippetMaker snippets;
    private final Ranker ranker;

    public SearchEngine(Analyzer analyzer, IndexManager manager, Ranker ranker, SnippetMaker snippets) {

        this.analyzer = analyzer;
        this.manager = manager;
        this.searcher = new Searcher(analyzer, manager.index(), ranker);
        this.snippets = snippets;
        this.ranker = ranker;
    }

    public void indexFolders(List<Path> folders, ProgressListener listener) {
        manager.indexFolders(folders, listener);
        Autocomplete fresh = new Autocomplete();
        for (Document doc : manager.index().allDocuments()) {
            fresh.add(doc);
        }
        autocomplete = fresh;
    }

    public List<Result> search(String query) {
        return searcher.search(query);
    }

    public List<String> suggest(String text) {
        return autocomplete.suggest(text);
    }

    public IndexStats stats() {
        return manager.stats();
    }

    public Snippet snippet(Document document, String query) {
        return snippets.make(document, searcher.queryTerms(query));
    }

    public ScoreBreakdown explain(Document document, String query) {
        return ranker.explain(searcher.queryTerms(query), document);
    }

    // how many documents contain this term, e.g. "java" -> 41
    public long documentsWith(String term) {
        return manager.index().docFrequency(term);
    }

    // each indexed term of the query back to the word the user typed, e.g. "invert" -> "inverted"
    public Map<String, String> typedWords(String query) {
        Map<String, String> words = new LinkedHashMap<>();
        for (String word : query.split("[\\s\"()]+")) {
            if (word.isEmpty() || word.equals("AND") || word.equals("OR") || word.equals("NOT")) {
                continue;
            }
            List<Token> tokens = analyzer.analyze(word);
            if (tokens.size() == 1) {                      // stop words give no token, skip them
                words.putIfAbsent(tokens.get(0).term(), word.toLowerCase(Locale.ROOT));
            }
        }
        return words;
    }

    public Map<Path, IndexStats> folderStats(List<Path> folders) {
        return manager.folderStats(folders);
    }

    public Map<String, Long> extensionCounts() {
        return manager.extensionCounts();
    }
}
