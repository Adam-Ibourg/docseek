package docseek.query;

import java.util.ArrayList;
import java.util.List;

import docseek.analysis.Analyzer;
import docseek.model.Token;

public class QueryParser {

    private final Analyzer analyzer;
    private List<QueryToken> tokens;
    private int pos;

    public QueryParser(Analyzer analyzer) {
        this.analyzer = analyzer;
    }

    // returns null when there is nothing to search for (empty query, only stopwords)
    public QueryNode parse(String query) {
        if (query == null) {
            return null;
        }
        if (countQuotes(query) % 2 != 0) {
            throw new QuerySyntaxException("missing closing \"");
        }

        tokens = QueryTokenizer.tokenize(query);
        pos = 0;
        if (tokens.isEmpty()) {
            return null;
        }

        QueryNode node = parseOr();
        if (pos < tokens.size()) {
            throw new QuerySyntaxException("unexpected " + current().text());
        }
        return node;
    }

    // a OR b, a b
    private QueryNode parseOr() {
        QueryNode left = parseAnd();
        while (is(QueryTokenType.OR) || startsOperand()) {
            if (is(QueryTokenType.OR)) {
                String operator = next().text();
                if (!startsOperand()) {
                    throw new QuerySyntaxException("expected a word after " + operator);
                }
            }
            QueryNode right = parseAnd();
            left = combine(left, right, false);
        }
        return left;
    }

    // a AND b, a NOT b (same as a AND NOT b)
    private QueryNode parseAnd() {
        QueryNode left = parsePrimary();
        while (is(QueryTokenType.AND) || is(QueryTokenType.NOT)) {
            if (is(QueryTokenType.AND)) {
                next();
            }
            QueryNode right = parsePrimary();
            left = combine(left, right, true);
        }
        return left;
    }

    // a word, a phrase, NOT something, or a group in parentheses
    private QueryNode parsePrimary() {
        if (pos >= tokens.size()) {
            String last = tokens.get(tokens.size() - 1).text();
            throw new QuerySyntaxException("expected a word after " + last);
        }

        QueryToken token = next();
        switch (token.type()) {
            case WORD:
            case PHRASE:
                return fromText(token.text());
            case NOT:
                QueryNode child = parsePrimary();
                return child == null ? null : new NotNode(child);
            case LPAREN:
                if (is(QueryTokenType.RPAREN)) {
                    throw new QuerySyntaxException("empty ()");
                }
                QueryNode inside = parseOr();
                if (!is(QueryTokenType.RPAREN)) {
                    throw new QuerySyntaxException("missing )");
                }
                next();
                return inside;
            default:
                throw new QuerySyntaxException("unexpected " + token.text());
        }
    }

    // runs the analyzer on a word or phrase: nothing left gives null, one term a TermNode, more a PhraseNode
    private QueryNode fromText(String text) {
        List<Token> analyzed = analyzer.analyze(text);
        if (analyzed.isEmpty()) {
            return null;
        }
        if (analyzed.size() == 1) {
            return new TermNode(analyzed.get(0).term());
        }

        int first = analyzed.get(0).position();
        List<Token> phrase = new ArrayList<>();
        for (Token t : analyzed) {
            phrase.add(new Token(t.term(), t.position() - first));
        }
        return new PhraseNode(phrase);
    }

    // a side can be null when it was only stopwords, then we keep the other side
    private QueryNode combine(QueryNode left, QueryNode right, boolean and) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return and ? new AndNode(left, right) : new OrNode(left, right);
    }

    private boolean startsOperand() {
        return is(QueryTokenType.WORD) || is(QueryTokenType.PHRASE)
                || is(QueryTokenType.LPAREN) || is(QueryTokenType.NOT);
    }

    private boolean is(QueryTokenType type) {
        return pos < tokens.size() && tokens.get(pos).type() == type;
    }

    private QueryToken current() {
        return tokens.get(pos);
    }

    private QueryToken next() {
        return tokens.get(pos++);
    }

    private static int countQuotes(String query) {
        int count = 0;
        for (char c : query.toCharArray()) {
            if (c == '"') {
                count++;
            }
        }
        return count;
    }
}
