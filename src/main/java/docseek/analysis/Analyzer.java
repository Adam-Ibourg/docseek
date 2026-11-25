package docseek.analysis;

import docseek.model.Token;

import java.util.List;

public interface Analyzer {
    List<Token> analyze(String text);
}
