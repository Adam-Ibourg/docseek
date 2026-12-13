package docseek.engine;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import docseek.analysis.Analyzer;
import docseek.autocomplete.Autocomplete;
import docseek.index.IndexManager;
import docseek.index.IndexStats;
import docseek.index.ProgressListener;
import docseek.model.Document;
import docseek.model.Result;
import docseek.rank.Ranker;
import docseek.rank.ScoreBreakdown;
import docseek.searcher.Searcher;
import docseek.snippet.Snippet;
import docseek.snippet.SnippetMaker;

public class SearchEngine {

    private final IndexManager manager;
    private final Searcher searcher;
    private volatile Autocomplete autocomplete = new Autocomplete();
    private final SnippetMaker snippets;
    private final Ranker ranker;

    public SearchEngine(Analyzer analyzer, IndexManager manager, Ranker ranker, SnippetMaker snippets) {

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

    public Map<Path, IndexStats> folderStats(List<Path> folders) {
        return manager.folderStats(folders);
    }

    public Map<String, Long> extensionCounts() {
        return manager.extensionCounts();
    }
}
