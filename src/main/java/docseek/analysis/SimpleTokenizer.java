package docseek.analysis;

import java.util.ArrayList;
import java.util.List;

public class SimpleTokenizer implements  Tokenizer{
    @Override
    public List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder token = new StringBuilder();

        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                token.append(Character.toLowerCase(c));
            } else if (!token.isEmpty()) {
                tokens.add(token.toString());
                token.setLength(0);          // empties the builder
            }
        }
        if (!token.isEmpty()) {
            tokens.add(token.toString());    // the last token
        }
        return  List.copyOf(tokens);
    }
}
