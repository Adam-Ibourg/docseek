package docseek.analysis;

import docseek.model.Token;

import java.util.ArrayList;
import java.util.List;

public class StandardAnalyzer implements Analyzer{

    private final Tokenizer tokenizer;
    private final StopwordFilter stopwordFilter;
    private final Stemmer stemmer;

    public StandardAnalyzer(Tokenizer tokenizer, StopwordFilter stopwordFilter, Stemmer stemmer) {
        this.tokenizer = tokenizer;
        this.stopwordFilter = stopwordFilter;
        this.stemmer = stemmer;
    }

    public List<Token> analyze(String text) {
        List<Token> tokens = new ArrayList<>();
        List<String> terms = tokenizer.tokenize(text);

        for (int i = 0; i < terms.size(); i++) {
            String term = terms.get(i);
            if (!stopwordFilter.isStopword(term)) {
                tokens.add(new Token(stemmer.stem(term), i));
            }
        }

        return tokens;
    }

}
