package docseek.snippet;

import docseek.model.Document;
import java.util.List;

public interface SnippetMaker {
    Snippet make(Document d, List<String> queryTerms);
}