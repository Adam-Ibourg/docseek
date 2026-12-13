package docseek.autocomplete;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.stream.Collectors;

import docseek.analysis.SimpleTokenizer;
import docseek.analysis.StopwordFilter;
import docseek.analysis.Tokenizer;
import docseek.model.Document;

public class Autocomplete {

    private static final int MAX_SUGGESTIONS = 5;
    private final Map<Path, Map<String, Integer>> counts = new HashMap<>();
    private final TreeMap<String, Integer> totals = new TreeMap<>();

    private final Tokenizer tokenizer;
    private final StopwordFilter stopwords;

    public Autocomplete(StopwordFilter stopwords) {
        tokenizer = new SimpleTokenizer();
        this.stopwords = stopwords;
    }

    public Autocomplete() {                       // default: same word rule as the index
        this(new StopwordFilter());
    }

    public void add(Document document) {
        remove(document.path());   // a changed file replaces its old counts

        Map<String, Integer> docCounts = tokenizer.tokenize(document.text()).stream()
                .filter(word -> !stopwords.isStopword(word))
                .collect(Collectors.toMap(word -> word, word -> 1, Integer::sum));

        counts.put(document.path(), docCounts);
        docCounts.forEach((word, n) -> totals.merge(word, n, Integer::sum));
    }

    public void remove(Path path) {
        Map<String, Integer> docCounts = counts.remove(path.toAbsolutePath().normalize());
        if (docCounts == null) {
            return;                                   // unknown document, nothing to do
        }

        docCounts.forEach((word, n) -> {
            int left = totals.get(word) - n;
            if (left == 0) {
                totals.remove(word);                  // no document has it any more, stop suggesting it
            } else {
                totals.put(word, left);
            }
        });
    }

    public List<String> suggest(String text) {
        // only complete while the user is in the middle of a word
        if (text == null || text.isEmpty() || !Character.isLetter(text.charAt(text.length() - 1))) {
            return List.of();
        }

        List<String> words = tokenizer.tokenize(text);
        String prefix = words.get(words.size() - 1);                         // last word, already lowercase
        String start = text.substring(0, text.length() - prefix.length());   // everything before it, as typed

        return topWords(prefix).stream().map(word -> start + word).toList();
    }

    private List<String> topWords(String prefix) {
        SortedMap<String, Integer> words = totals.subMap(prefix, prefix + Character.MAX_VALUE);
        return words.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .limit(MAX_SUGGESTIONS)
                .map(Map.Entry::getKey)
                .toList();

    }
}
