package docseek.ui;

import docseek.model.Document;
import docseek.model.Result;
import docseek.snippet.Snippet;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

// what the search controller needs from the screen, so tests can use a fake one
interface SearchScreen {
    void onSearch(Consumer<String> action);
    void showResults(List<Result> found, Function<Document, Snippet> snippetOf,
                     Function<Document, Explanation> explainOf);
    void showCount(int found, long millis);    // "18 documents found in 4 ms"
    void showRanking(String name);             // "TF-IDF" or "BM25", set once
    void showError(String text);
    void showNote(String text);                // a calm message, e.g. while indexing
    void showSearching();                      // a search started, its results come later
    void onType(Consumer<String> action);
    void showSuggestions(List<String> suggestions);
    void onOpen(Consumer<Document> action);         // the user wants to open a result
    void onShowFolder(Consumer<Document> action);   // the user wants the result's folder
}
