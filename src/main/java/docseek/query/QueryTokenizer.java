package docseek.query;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class QueryTokenizer {

    
    private static Map<String, Supplier<QueryToken>> operatorsMap = Map.of(
            "AND", () -> new QueryToken(QueryTokenType.AND, "AND"),
            "OR", () -> new QueryToken(QueryTokenType.OR, "OR"),
            "NOT", () -> new QueryToken(QueryTokenType.NOT, "NOT")
    );

    static public List<QueryToken> tokenize(String query) {

        Deque<QueryToken> parseStack = new ArrayDeque<>();

        for (int i = 0; i < query.length(); i++) {
            char c = query.charAt(i);

            if (isSpace(c)) {
                continue;
            }
            switch (c) {
                case '(':
                    parseStack.push(new QueryToken(QueryTokenType.LPAREN, "("));
                    break;
                case ')':
                    parseStack.push(new QueryToken(QueryTokenType.RPAREN, ")"));
                    break;
                case '"':
                    int end = query.indexOf("\"", i + 1);
                    if (end == -1) {
                        end = query.length();
                    }
                    parseStack.push(new QueryToken(QueryTokenType.PHRASE, query.substring(i + 1, end)));
                    i = end;
                    break;
                default:
                    int start = i;
                    c = query.charAt(i);
                    while ((!isSpace(c)) && c != '(' && c != ')' && c != '"') {
                        i++;
                        if (i == query.length()) {
                            break;
                        }
                        c = query.charAt(i);

                    }
                    String word = query.substring(start, i--);

                    Supplier<QueryToken> supp;
                    if ((supp = operatorsMap.get(word)) != null) {
                        parseStack.push(supp.get());
                    } else {
                        parseStack.push(new QueryToken(QueryTokenType.WORD, word));
                    }
                    break;
            }

        }
        List<QueryToken> list = new ArrayList<>(parseStack);
        Collections.reverse(list);
        return list;
    }

    private static boolean isSpace(char c) {
        return Character.isWhitespace(c) || Character.isSpaceChar(c);
    }
}
