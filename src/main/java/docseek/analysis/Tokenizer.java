package docseek.analysis;

import java.util.List;

public interface Tokenizer {

    List<String> tokenize(String text);
}
