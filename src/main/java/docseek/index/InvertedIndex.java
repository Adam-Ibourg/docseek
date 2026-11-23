package docseek.index;

import java.util.*;
import docseek.model.Document;
import docseek.model.Posting;

public class InvertedIndex {

    private final Map<String, List<Posting>> index = new HashMap<>();

    public void add(String term,  Posting posting){
        index.computeIfAbsent(term, t->new ArrayList<>()).add(posting);
    }

    public List<Posting>  get(String term) {
        List<Posting> postings = index.get(term);
        if (postings == null) {
            return Collections.emptyList();
        }
        return Collections.unmodifiableList(postings);
    }

    public long docCount(){
        return index.values().stream().flatMap(List::stream).map(Posting::getDocument).distinct().count();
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
