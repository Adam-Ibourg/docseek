package docseek.rank;

import docseek.model.Document;

import java.util.List;

public interface Ranker {

    double score(List<String> terms, Document document);
}
