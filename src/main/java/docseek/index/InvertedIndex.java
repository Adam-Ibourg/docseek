package docseek.index;

import java.util.*;
import docseek.model.Document;

public class InvertedIndex {

    private final Map<String, Map<Document, Long>> index = new HashMap<>();

    public void add(String term, long count, Document document){
        index.computeIfAbsent(term, t -> new HashMap<>()).put(document,count);
    }

    public  Map<Document, Long> get(String term) {
        Map<Document, Long> documents = index.get(term);
        if (documents == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(documents);
    }

    public long docCount(){
        return index.values().stream().map(Map::keySet).flatMap(Set::stream).distinct().count();
    }


    public long termFrequency(String term, Document d){
        Map<Document, Long> documents = index.get(term);
        if (documents == null) {
            return 0;
        }

        Long termFreq = documents.get(d);
        if (termFreq==null) {
            return 0;
        }

        return termFreq;
    }





}
