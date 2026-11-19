package docseek.index;

import java.util.*;
import docseek.model.Document;

public class InvertedIndex {

    private final Map<String, Set<Document>> index = new HashMap<>();

    public void add(String word, Document document){
        index.computeIfAbsent(word, w -> new HashSet<>()).add(document);
    }

    public Set<Document> get(String word) {
        Set<Document> documents = index.get(word);
        if (documents == null) {
            return Collections.emptySet();
        }
        return Collections.unmodifiableSet(documents);
    }
}
