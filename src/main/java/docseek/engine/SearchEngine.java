package docseek.engine;

import java.nio.file.Path;
import java.util.List;

import docseek.analysis.Analyzer;
import docseek.autocomplete.Autocomplete;
import docseek.index.IndexManager;
import docseek.index.IndexStats;
import docseek.index.ProgressListener;
import docseek.model.Document;
import docseek.model.Result;
import docseek.rank.Ranker;
import docseek.searcher.Searcher;

public class SearchEngine {

    private final IndexManager manager;
    private final Searcher searcher;
    private volatile Autocomplete autocomplete = new Autocomplete();

    public SearchEngine(Analyzer analyzer, IndexManager manager, Ranker ranker) {

        this.manager = manager;
        this.searcher = new Searcher(analyzer, manager.index(), ranker);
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
}
