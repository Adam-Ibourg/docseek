package docseek.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javafx.scene.control.IndexRange;
import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import org.reactfx.util.Either;

// the query box rules without any screen, so they can be tested on their own
final class QueryChips {

    // a quoted phrase (even if not closed yet), or AND / OR / NOT as a whole word
    private static final Pattern SYNTAX = Pattern.compile("\"[^\"]*\"?|\\b(AND|OR|NOT)\\b");

    private QueryChips() {
    }

    // where a typed operator should become a chip: a whole word, outside quotes, with a space after it
    static List<IndexRange> chipRanges(String text) {
        List<IndexRange> ranges = new ArrayList<>();
        Matcher m = SYNTAX.matcher(text);
        while (m.find()) {
            if (m.group(1) != null && m.end() < text.length() && text.charAt(m.end()) == ' ') {
                ranges.add(new IndexRange(m.start(), m.end()));
            }
        }
        return ranges;
    }

    static String toQuery(List<Either<String, Operator>> segments) {
        StringBuilder query = new StringBuilder();
        for (Either<String, Operator> seg : segments) {
            query.append(seg.unify(text -> text, Operator::word));
        }
        return query.toString();
    }

    // phrases get underlined, an operator still being typed is bold
    static StyleSpans<Collection<String>> highlight(String text) {
        StyleSpansBuilder<Collection<String>> spans = new StyleSpansBuilder<>();
        Matcher m = SYNTAX.matcher(text);
        int last = 0;
        while (m.find()) {
            spans.add(Collections.emptyList(), m.start() - last);          // plain text before the match
            String style = m.group(1) != null ? "operator" : "phrase";
            spans.add(Collections.singleton(style), m.end() - m.start());  // the match itself
            last = m.end();
        }
        spans.add(Collections.emptyList(), text.length() - last);          // plain text after the last match
        return spans.create();
    }
}
