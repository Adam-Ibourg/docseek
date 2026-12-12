package docseek.index;

import java.util.*;
import docseek.model.Document;
import docseek.model.Posting;

public class InvertedIndex {

    private final Map<String, List<Posting>> index = new HashMap<>();
    private final Map<Document, Integer> documentLengths = new HashMap<>();

    public void addDocument(Document d) {
        documentLengths.putIfAbsent(d, 0);
    }

    public void add(String term, Posting posting) {
        index.computeIfAbsent(term, t->new ArrayList<>()).add(posting);
        documentLengths.merge(posting.getDocument(), posting.tf(), Integer::sum);
    }

    public List<Posting>  get(String term) {
        List<Posting> postings = index.get(term);
        if (postings == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(postings);
    }

    public long docCount(){
        return documentLengths.size();
    }

    public long docFrequency(String term) {
        return get(term).size();
    }

    public int docLength(Document d) {
        return documentLengths.getOrDefault(d, 0);
    }

    public double averageDocLength() {
        return documentLengths.values().stream()
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0);
    }

    public Set<Document> allDocuments() {
        return Collections.unmodifiableSet(documentLengths.keySet());
    }

    public Set<String> terms() {
        return Collections.unmodifiableSet(index.keySet());
    }

    public void remove(Document d) {
        index.values().forEach(list -> list.removeIf(p -> p.getDocument().equals(d)));
        index.values().removeIf(List::isEmpty);
        documentLengths.remove(d);
    }

    public long termFrequency(String term, Document d){
        List<Posting> postings = index.get(term);
        if (postings == null) {
            return 0;
        }

        Posting posting = postings.stream().filter(p->p.getDocument().equals(d)).findFirst().orElse(null);
        if (posting==null) {
            return 0;
        }

        return posting.tf();
    }

}
