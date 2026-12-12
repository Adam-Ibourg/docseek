package docseek.query;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import docseek.index.InvertedIndex;
import docseek.model.Document;
import docseek.model.Posting;
import docseek.model.Token;

public record PhraseNode(List<Token> tokens) implements QueryNode {

    @Override
    public Set<Document> interpret(InvertedIndex index) {
        List<Map<Document, List<Integer>>> mapPerToken = tokens.stream()
                .map(t -> index.get(t.term()).stream()
                        .collect(Collectors.toMap(Posting::getDocument, Posting::getPositions)))
                .toList();
        if (mapPerToken.isEmpty()) {
            return Collections.emptySet();
        }
        Set<Document> candidates = new HashSet<>(mapPerToken.get(0).keySet());
        for (Map<Document, List<Integer>> map : mapPerToken) {
            if (map.isEmpty()) {
                return Set.of();          // one term appears nowhere, so no doc can match
            }
            candidates.retainAll(map.keySet());   // keep only docs that are also in this map
        }

        Set<Document> results = new HashSet<>();
        for (Document doc : candidates) { // for each candidate

            for (int start : mapPerToken.get(0).get(doc)) { // every position of the first term as a possible start
                boolean match = true;
                for (int i = 1; i < tokens.size(); i++) {
                    int offset = tokens.get(i).position() - tokens.get(0).position(); // offset in the real phrase query
                    if (!mapPerToken.get(i).get(doc).contains(start + offset)) {

                        match = false;
                        break;
                    }
                }
                if (match) {
                    results.add(doc);
                    break;
                }

            }
        }
        return results;
    }

    @Override
    public Set<String> positiveTerms() {
        Set<String> terms = new HashSet<>();
        for (Token t : tokens) {
            terms.add(t.term());
        }
        return terms;
    }

}
