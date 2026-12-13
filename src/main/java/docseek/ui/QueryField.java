package docseek.ui;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.event.EventHandler;
import javafx.scene.Node;
import javafx.scene.control.IndexRange;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import org.fxmisc.richtext.GenericStyledArea;
import org.fxmisc.richtext.StyledTextArea;
import org.fxmisc.richtext.model.NodeSegmentOpsBase;
import org.fxmisc.richtext.model.SegmentOps;
import org.fxmisc.richtext.model.TextOps;
import org.reactfx.util.Either;

// a one-line query box where AND / OR / NOT show as rounded chips
class QueryField extends GenericStyledArea<Collection<String>, Either<String, Operator>, Collection<String>> {

    // how a chip behaves as a piece of the text: length 1, never split or merged
    static class OperatorOps extends NodeSegmentOpsBase<Operator, Collection<String>> {
        OperatorOps() {
            super(new Operator(""));
        }

        @Override
        public int length(Operator op) {
            return op.word().isEmpty() ? 0 : 1;
        }
    }

    private static final TextOps<Either<String, Operator>, Collection<String>> OPS =
            SegmentOps.<Collection<String>>styledTextOps()._or(new OperatorOps(), (a, b) -> Optional.empty());

    private EventHandler<ActionEvent> onAction = event -> { };

    QueryField() {
        super(Collections.emptyList(), (flow, style) -> flow.getStyleClass().addAll(style),
                Collections.emptyList(), OPS,
                seg -> seg.getSegment().unify(
                        text -> StyledTextArea.createStyledTextNode(text, seg.getStyle(),
                                (node, style) -> node.getStyleClass().addAll(style)),
                        op -> chip(op.word())));
        getStyleClass().add("query-box");
        setWrapText(false);

        addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {             // Enter searches, no second line
                event.consume();
                onAction.handle(new ActionEvent(this, this));
            }
        });
        textProperty().addListener((obs, oldText, newText) -> {
            setStyleSpans(0, QueryChips.highlight(newText));
            Platform.runLater(this::tidy);                      // not while the change is still going on
        });
    }

    private static Node chip(String word) {
        Label chip = new Label(word);
        chip.getStyleClass().add("operator-chip");             // padding, radius, gap, colors all in CSS
        return chip;
    }

    void setOnAction(EventHandler<ActionEvent> handler) {
        this.onAction = handler;
    }

    // the plain query, with the chips turned back into words
    String query() {
        return QueryChips.toQuery(getParagraph(0).getSegments());
    }

    // put a whole query in the box, chips included, caret at the end
    void setQuery(String text) {
        replaceText(text);
        tidy();
        moveTo(getLength());
    }

    // new lines and tabs become spaces, "AND " typed as text becomes a chip
    void tidy() {
        String text = getText();
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == '\n' || text.charAt(i) == '\t') {
                replaceText(i, i + 1, " ");
            }
        }
        List<IndexRange> found = QueryChips.chipRanges(getText());
        int caret = getCaretPosition();
        for (int i = found.size() - 1; i >= 0; i--) {           // from the end, so earlier positions stay right
            IndexRange r = found.get(i);
            String word = getText(r.getStart(), r.getEnd());
            replace(r.getStart(), r.getEnd(), Either.right(new Operator(word)), Collections.emptyList());
            if (caret >= r.getEnd()) {
                caret -= r.getLength() - 1;                     // three letters became one chip
            } else if (caret > r.getStart()) {
                caret = r.getStart() + 1;
            }
        }
        if (!found.isEmpty()) {
            moveTo(caret);                                      // replace() would leave the caret after the chip
        }
    }
}
