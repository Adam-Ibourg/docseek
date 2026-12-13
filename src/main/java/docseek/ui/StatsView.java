package docseek.ui;

import docseek.index.IndexStats;
import java.util.List;
import java.util.Locale;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class StatsView {

    private final VBox root = new VBox();
    private final Label documents = new Label();
    private final Label terms = new Label();
    private final Label average = new Label();
    private final GridPane folders = new GridPane();
    private static final double BAR_WIDTH = 240;   // the longest bar, in pixels
    private final GridPane fileTypes = new GridPane();

    public StatsView() {
        Label title = new Label("Your index at a glance");
        title.getStyleClass().add("title");
        Label subtitle = new Label("Everything DocSeek has read so far.");
        subtitle.getStyleClass().add("subtitle");

        GridPane totals = new GridPane();
        totals.getStyleClass().add("totals");
        addRow(totals, 0, "Documents", documents);
        addRow(totals, 1, "Distinct terms", terms);
        addRow(totals, 2, "Average document", average);

        Label foldersTitle = new Label("Documents by folder");
        foldersTitle.getStyleClass().add("section");
        folders.getStyleClass().add("folders");

        root.getChildren().addAll(title, subtitle, totals, foldersTitle, folders);

        Label typesTitle = new Label("File types");
        typesTitle.getStyleClass().add("section");
        fileTypes.getStyleClass().add("types");
        root.getChildren().addAll(typesTitle, fileTypes);

        root.getStyleClass().add("page");
    }

    private void addRow(GridPane grid, int row, String name, Label value) {
        value.getStyleClass().add("red-pen");
        grid.add(new Label(name), 0, row);   // column 0, this row
        grid.add(value, 1, row);             // column 1, this row
        GridPane.setHalignment(value, HPos.RIGHT);
    }

    public void show(IndexStats stats) {
        documents.setText(number(stats.documents()));
        terms.setText(number(stats.terms()));
        average.setText(words(stats.averageLength()));
    }

    public void showFolders(List<FolderRow> rows, IndexStats all) {
        folders.getChildren().clear();   // remove the old rows before redrawing
        addFolderRow(0, "Folder", "Terms", "Avg. length", "Documents", "header");
        int row = 1;
        for (FolderRow f : rows) {
            addFolderRow(row, f.folder(), number(f.terms()), words(f.averageLength()), number(f.documents()), "folder-row");
            row++;
        }
        addFolderRow(row, "All folders", number(all.terms()), words(all.averageLength()), number(all.documents()), "sum-row");
    }

    private void addFolderRow(int row, String folder, String terms, String avg, String docs, String style) {
        Label[] cells = { new Label(folder), new Label(terms), new Label(avg), new Label(docs) };
        for (int col = 0; col < cells.length; col++) {
            cells[col].getStyleClass().add(style);
            cells[col].setMaxWidth(Double.MAX_VALUE);           // fill the column so the lines join up
            if (col > 0) {
                cells[col].setAlignment(Pos.CENTER_RIGHT);      // numbers line up on the right
            }
            folders.add(cells[col], col, row);
        }
    }

    public void showFileTypes(List<TypeRow> rows) {
        fileTypes.getChildren().clear();
        long max = 1;                                  // 1, not 0, so we never divide by zero
        for (TypeRow t : rows) {
            max = Math.max(max, t.documents());
        }
        int row = 0;
        for (TypeRow t : rows) {
            Region bar = new Region();
            bar.getStyleClass().add("bar");
            bar.setPrefWidth(BAR_WIDTH * t.documents() / max);
            bar.setMaxWidth(Region.USE_PREF_SIZE);     // don't stretch to the widest bar
            fileTypes.add(new Label(t.extension()), 0, row);
            fileTypes.add(bar, 1, row);
            fileTypes.add(new Label(number(t.documents())), 2, row);
            row++;
        }
    }

    private static String number(long n) {
        return String.format(Locale.US, "%,d", n);
    }

    private static String words(double n) {
        return String.format(Locale.US, "%.0f words", n);
    }

    public Parent getRoot() {
        return root;
    }
}
