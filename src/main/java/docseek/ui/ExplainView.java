package docseek.ui;

import docseek.model.Document;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

// the right panel: why the picked result scored what it did
class ExplainView {

    private static final String[] PLACES = {"first", "second", "third"};
    private static final DateTimeFormatter EDITED = DateTimeFormatter.ofPattern("MMM d", Locale.US);

    private final VBox root = new VBox();
    private final Label heading = new Label();
    private final Label meta = new Label();
    private final GridPane table = new GridPane();
    private final Button open = new Button("Open file");
    private final Button showFolder = new Button("Show in folder");

    ExplainView() {
        heading.getStyleClass().add("explain-title");
        heading.setWrapText(true);
        meta.getStyleClass().add("explain-meta");
        Label help = new Label("Each word earns points for how often it shows up here, "
                + "and more points for being rare across your documents.");
        help.getStyleClass().add("explain-help");
        help.setWrapText(true);

        ColumnConstraints words = new ColumnConstraints();
        words.setHgrow(Priority.ALWAYS);                       // the word column takes the spare width
        ColumnConstraints points = new ColumnConstraints(96);  // the red margin column
        table.getColumnConstraints().addAll(words, points);
        table.getStyleClass().add("explain-table");

        open.getStyleClass().add("primary");
        showFolder.getStyleClass().add("outline");
        HBox actions = new HBox(10, open, showFolder);

        VBox top = new VBox(heading, meta);
        top.getStyleClass().add("explain-top");
        root.getChildren().addAll(top, help, table, actions);
        root.getStyleClass().add("explain");
        root.managedProperty().bind(root.visibleProperty());   // hidden = takes no space
        root.setVisible(false);                                // until a result is picked
    }

    void show(Document doc, Explanation explanation, String place, int rank) {
        heading.setText("Why " + doc.path().getFileName() + " ranks " + rankText(rank));
        meta.setText(String.join(" · ", metaParts(doc.path(), place)));

        table.getChildren().clear();
        table.add(cell("explain-head", new Label("Word in your query")), 0, 0);
        table.add(cell("explain-head-points", new Label("Points")), 1, 0);
        int row = 1;
        for (Explanation.Row word : explanation.rows()) {
            table.add(wordCell(word, explanation), 0, row);
            table.add(cell("explain-points", new Label(points(word.points()))), 1, row);
            row++;
        }
        table.add(cell("explain-total-word", new Label("Total score")), 0, row);
        table.add(cell("explain-total", new Label(points(explanation.total()))), 1, row);
        root.setVisible(true);
    }

    void onOpen(Runnable action) {
        open.setOnAction(event -> action.run());
    }

    void onShowFolder(Runnable action) {
        showFolder.setOnAction(event -> action.run());
    }

    void hide() {
        root.setVisible(false);
    }

    // word, "3 times here · in 41 of 1,248 documents", then a bar for its share of the total
    private static VBox wordCell(Explanation.Row word, Explanation explanation) {
        Label name = new Label(word.word());
        name.getStyleClass().add("explain-word");
        Label counts = new Label(String.format(Locale.US, "%d %s here · in %,d of %,d documents",
                word.timesHere(), word.timesHere() == 1 ? "time" : "times",
                word.documentsWith(), explanation.documents()));
        counts.getStyleClass().add("explain-counts");
        Region bar = new Region();
        bar.getStyleClass().add("bar");
        bar.setMaxWidth(Region.USE_PREF_SIZE);
        VBox cell = cell("explain-cell", name, counts, bar);
        double share = explanation.total() == 0 ? 0 : word.points() / explanation.total();
        bar.prefWidthProperty().bind(Bindings.createDoubleBinding(  // padding comes from CSS, so read it live
                () -> (cell.getWidth() - cell.snappedLeftInset() - cell.snappedRightInset()) * share,
                cell.widthProperty(), cell.insetsProperty()));
        return cell;
    }

    private static VBox cell(String style, Region... children) {
        VBox cell = new VBox(children);
        cell.getStyleClass().add(style);
        cell.setMaxHeight(Double.MAX_VALUE);                 // both cells of a row are as tall as the taller one
        return cell;
    }

    // "docseek repo / src / index", then size and date when the file is on disk
    private static List<String> metaParts(Path file, String place) {
        List<String> parts = new ArrayList<>();
        parts.add(place);
        try {
            parts.add(size(Files.size(file)));
            parts.add("edited " + EDITED.format(Files.getLastModifiedTime(file).toInstant()
                    .atZone(ZoneId.systemDefault())));
        } catch (IOException e) {
            // not on disk (moved, or sample data): the place is enough
        }
        return parts;
    }

    private static String size(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.US, "%.1f KB", bytes / 1024.0);
        }
        return String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024));
    }

    private static String rankText(int rank) {
        return rank <= PLACES.length ? PLACES[rank - 1] : "#" + rank;
    }

    private static String points(double value) {
        return String.format(Locale.US, "%.2f", value);
    }

    Parent getRoot() {
        return root;
    }
}
