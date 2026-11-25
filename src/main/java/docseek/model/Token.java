package docseek.model;

public record Token(String term, int position) {
    public Token {
        if (term == null) throw new NullPointerException("term can't be null");
    }
}
