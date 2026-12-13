package docseek.ui;

import docseek.model.Document;
import docseek.model.Result;
import docseek.snippet.Snippet;
import docseek.snippet.Span;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;

// one result: name, where it lives, snippet, and the score in the red margin
class ResultCell extends ListCell<Result> {

    private final Label name = new Label();
    private final Label place = new Label();
    private final Label score = new Label();
    private final TextFlow snippet = new TextFlow();
    private final Function<Document, Snippet> snippetOf;
    private final Supplier<List<Path>> roots;
    private final HBox row;

    ResultCell(Function<Document, Snippet> snippetOf, Supplier<List<Path>> roots) {
        this.snippetOf = snippetOf;
        this.roots = roots;
        name.getStyleClass().add("result-name");
        place.getStyleClass().add("result-place");
        snippet.getStyleClass().add("snippet");

        VBox text = new VBox(name, place, snippet);
        text.getStyleClass().add("result-text");
        VBox.setMargin(snippet, new Insets(8, 0, 0, 0));

        VBox margin = new VBox(score);
        margin.getStyleClass().add("result-margin");     // 92 px, pink rule on the left, score at the top right

        row = new HBox(text, margin);                    // no gap: the rule touches the text column
        HBox.setHgrow(text, Priority.ALWAYS);
        setPrefWidth(0);                                 // follow the list's width, so long snippets wrap
    }

    @Override
    protected void updateItem(Result result, boolean empty) {
        super.updateItem(result, empty);
        if (empty || result == null) {
            setGraphic(null);                            // an empty row shows nothing
        } else {
            Document doc = result.getDocument();
            name.setText(doc.path().getFileName().toString());
            place.setText(Places.place(doc.path(), roots.get()));
            score.setText(String.format(Locale.US, "%.2f", result.getScore()));
            snippet.getChildren().setAll(pieces(snippetOf.apply(doc), doc.text()));
            setGraphic(row);
        }
    }

    // highlights with only spaces between them become one pill: "inverted index", not "inverted" "index"
    private static List<Span> joined(Snippet s) {
        List<Span> spans = new ArrayList<>();
        for (Span span : s.highlights()) {
            Span previous = spans.isEmpty() ? null : spans.get(spans.size() - 1);
            if (previous != null && s.text().substring(previous.end(), span.start()).isBlank()) {
                spans.set(spans.size() - 1, new Span(previous.start(), span.end()));
            } else {
                spans.add(span);
            }
        }
        return spans;
    }

    // "…" where the snippet was cut, plain text, then a pill for each highlighted word
    static List<Node> pieces(Snippet s, String wholeText) {
        String whole = wholeText.strip();
        String part = s.text().strip();
        List<Node> parts = new ArrayList<>();
        if (!whole.startsWith(part)) {
            parts.add(new Text("…"));
        }
        int last = 0;
        for (Span span : joined(s)) {
            parts.add(new Text(flat(s.text().substring(last, span.start()))));
            Label hit = new Label(flat(s.text().substring(span.start(), span.end())));
            hit.getStyleClass().add("hit");
            parts.add(hit);
            last = span.end();
        }
        parts.add(new Text(flat(s.text().substring(last))));
        if (!whole.endsWith(part)) {
            parts.add(new Text("…"));
        }
        return parts;
    }

    // code keeps its line breaks and indents, the result row shows it on one flowing line
    private static String flat(String text) {
        return text.replaceAll("\\s+", " ");
    }
}
