package docseek.analysis;

import java.util.ArrayList;
import java.util.List;

public class SimpleTokenizer implements  Tokenizer{
    @Override
    public List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        StringBuilder word = new StringBuilder();

        for (char c : text.toCharArray()) {
            if (Character.isLetter(c)) {
                word.append(Character.toLowerCase(c));
            } else if (!word.isEmpty()) {
                tokens.add(word.toString());
                word.setLength(0);          // empties the builder
            }
        }
        if (!word.isEmpty()) {
            tokens.add(word.toString());    // the last word
        }
        return  List.copyOf(tokens);
    }
}
