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
import docseek.index.InvertedIndex;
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
    private volatile Searcher searcher;
    private volatile Autocomplete autocomplete;
    private final SnippetMaker snippets;
    private volatile Ranker ranker;

    public SearchEngine(Analyzer analyzer, IndexManager manager, Ranker ranker, SnippetMaker snippets) {

        this.analyzer = analyzer;
        this.manager = manager;
        this.searcher = new Searcher(analyzer, manager.index(), ranker);
        this.snippets = snippets;
        this.ranker = ranker;
        this.autocomplete = suggestionsFrom(manager.index());   // an index loaded from the database
    }

    // TF-IDF or BM25 from the Settings page, used from the next search
    public void useRanker(Ranker ranker) {
        this.searcher = new Searcher(analyzer, manager.index(), ranker);
        this.ranker = ranker;
    }

    // folders = every folder the user keeps, files outside them leave the index
    public void indexFolders(List<Path> folders, ProgressListener listener) {
        forgetOutside(folders);
        manager.indexFolders(folders, listener);
        autocomplete = suggestionsFrom(manager.index());
    }

    // Clear index on the Settings page: no folder kept, so every file leaves and the empty index is saved
    public void clear() {
        indexFolders(List.of(), (done, total, file) -> { });
    }

    private void forgetOutside(List<Path> folders) {
        List<Path> roots = folders.stream().map(f -> f.toAbsolutePath().normalize()).toList();
        for (Document doc : List.copyOf(manager.index().allDocuments())) {
            if (roots.stream().noneMatch(doc.path()::startsWith)) {
                manager.index().remove(doc);
            }
        }
    }

    private static Autocomplete suggestionsFrom(InvertedIndex index) {
        Autocomplete fresh = new Autocomplete();
        for (Document doc : index.allDocuments()) {
            fresh.add(doc);
        }
        return fresh;
    }

    public int changedFiles(List<Path> folders) {
        return manager.changedFiles(folders);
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
