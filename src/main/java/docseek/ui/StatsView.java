package docseek.ui;

import docseek.index.IndexStats;
import java.util.List;
import java.util.Locale;
import javafx.beans.binding.Bindings;
import javafx.css.PseudoClass;
import javafx.geometry.HPos;
import javafx.geometry.Pos;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

// the Stats page: header, folder table, indexing runs chart, and the number cards on the right
public class StatsView implements StatsScreen {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");

    private final GridPane page = new GridPane();
    private final ScrollPane root = new ScrollPane(page);    // small windows can scroll down
    private final Label empty = new Label("Nothing indexed yet. Add a folder on the Folders page and click Index now.");
    private final Label changed = new Label();
    private final HBox note;
    private final Button reindex = new Button("Re-index now");

    private final Label folderCount = new Label();
    private final GridPane folders = new GridPane();
    private final Label runRange = new Label();
    private final HBox bars = new HBox();
    private final HBox days = new HBox();
    private final Label documents = new Label();
    private final Label terms = new Label();
    private final Label average = new Label();
    private final GridPane fileTypes = new GridPane();
    private final VBox foldersPanel;
    private final VBox runsPanel;
    private final VBox side;

    public StatsView() {
        Label title = new Label("Your index at a glance");
        title.getStyleClass().add("stats-title");
        Label subtitle = new Label("Everything DocSeek has read so far, counted straight from the database.");
        subtitle.getStyleClass().add("stats-subtitle");
        Region dot = new Region();
        dot.getStyleClass().add("note-dot");
        note = new HBox(dot, changed);
        note.getStyleClass().add("note");
        note.managedProperty().bind(note.visibleProperty());
        note.setVisible(false);                                  // until showChanged says files changed
        reindex.getStyleClass().add("primary");
        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);                    // pushes the button to the right
        HBox header = new HBox(new VBox(title, subtitle), note, push, reindex);
        header.getStyleClass().add("stats-header");

        folders.getStyleClass().add("stats-table");
        ColumnConstraints folderColumn = new ColumnConstraints();
        folderColumn.setHgrow(Priority.ALWAYS);
        folders.getColumnConstraints().addAll(folderColumn, percent(22), percent(29),
                new ColumnConstraints(130));                      // the red margin column
        foldersPanel = panel("Documents by folder", folderCount, folders);

        bars.getStyleClass().add("run-bars");
        days.getStyleClass().add("run-days");
        VBox chart = new VBox(bars, days);
        chart.getStyleClass().add("run-chart");
        runsPanel = panel("Documents after each indexing run", runRange, chart);

        fileTypes.getStyleClass().add("type-grid");
        ColumnConstraints barColumn = new ColumnConstraints();
        barColumn.setHgrow(Priority.ALWAYS);
        fileTypes.getColumnConstraints().addAll(new ColumnConstraints(70), barColumn, new ColumnConstraints(64));
        Label typesTitle = new Label("File types");
        typesTitle.getStyleClass().add("card-key");
        VBox types = new VBox(typesTitle, fileTypes);
        types.getStyleClass().add("stats-card");
        side = new VBox(card("Documents", documents, null), card("Distinct terms", terms, null),
                card("Average document", average, "words"), types);
        side.getStyleClass().add("stats-side");

        empty.getStyleClass().add("empty");
        empty.setWrapText(true);
        for (Node node : List.of(empty, foldersPanel, runsPanel, side, reindex)) {
            node.managedProperty().bind(node.visibleProperty());  // hidden = takes no space
        }
        empty.setVisible(false);

        ColumnConstraints main = new ColumnConstraints();
        main.setHgrow(Priority.ALWAYS);
        page.getColumnConstraints().addAll(main, new ColumnConstraints(300));
        page.add(header, 0, 0, 2, 1);                            // header spans both columns
        page.add(empty, 0, 1, 2, 1);
        page.add(foldersPanel, 0, 1);
        page.add(runsPanel, 0, 2);
        page.add(side, 1, 1, 1, 2);                              // the cards take both rows on the right
        GridPane.setValignment(side, VPos.TOP);
        page.getStyleClass().add("stats-page");
        root.setFitToWidth(true);                                // the page takes the full width, only scrolls down
    }

    // a column that takes this share of the table, like the mock's HTML table spreads its spare width
    private static ColumnConstraints percent(double share) {
        ColumnConstraints column = new ColumnConstraints();
        column.setPercentWidth(share);
        return column;
    }

    // bordered panel: bold title on the left, small text on the right, then the content
    private static VBox panel(String title, Label aside, Node content) {
        Label name = new Label(title);
        name.getStyleClass().add("panel-title");
        aside.getStyleClass().add("panel-aside");
        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);
        HBox head = new HBox(name, push, aside);
        head.getStyleClass().add("panel-head");
        VBox panel = new VBox(head, content);
        panel.getStyleClass().add("stats-panel");
        return panel;
    }

    // "Documents" over a big "1,248", with an optional small unit after the number
    private static VBox card(String key, Label value, String unit) {
        Label name = new Label(key);
        name.getStyleClass().add("card-key");
        value.getStyleClass().add("card-value");
        HBox line = new HBox(value);
        line.setAlignment(Pos.BASELINE_LEFT);
        if (unit != null) {
            Label small = new Label(unit);
            small.getStyleClass().add("card-unit");
            line.getChildren().add(small);
        }
        VBox card = new VBox(name, line);
        card.getStyleClass().add("stats-card");
        return card;
    }

    @Override
    public void showEmpty() {
        setEmpty(true);
    }

    private void setEmpty(boolean nothing) {
        empty.setVisible(nothing);
        foldersPanel.setVisible(!nothing);
        runsPanel.setVisible(!nothing);
        side.setVisible(!nothing);
        reindex.setVisible(!nothing);       // nothing to re-index yet: the Folders page comes first
        if (nothing) {
            note.setVisible(false);         // an old "3 files changed" means nothing on an empty index
        }
    }

    @Override
    public void show(IndexStats stats) {
        setEmpty(false);
        documents.setText(number(stats.documents()));
        terms.setText(number(stats.terms()));
        average.setText(String.format(Locale.US, "%.0f", stats.averageLength()));
    }

    @Override
    public void showFolders(List<FolderRow> rows, IndexStats all) {
        folders.getChildren().clear();   // remove the old rows before redrawing
        folderCount.setText(rows.size() == 1 ? "1 folder" : rows.size() + " folders");
        addFolderRow(0, "table-head", "Folder", "Terms", "Avg. length", "Documents");
        int row = 1;
        for (FolderRow f : rows) {
            addFolderRow(row, "table-cell", f.folder(), number(f.terms()), words(f.averageLength()), number(f.documents()));
            row++;
        }
        addFolderRow(row, "table-sum", "All folders", number(all.terms()), words(all.averageLength()), number(all.documents()));
    }

    private void addFolderRow(int row, String style, String folder, String terms, String avg, String docs) {
        String[] texts = {folder, terms, avg, docs};
        for (int col = 0; col < texts.length; col++) {
            Label cell = new Label(texts[col]);
            cell.getStyleClass().addAll(style, col == 3 ? "margin-cell" : "plain-cell");
            cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);   // fill the cell so the lines join up
            cell.setAlignment(col == 0 ? Pos.CENTER_LEFT : Pos.CENTER_RIGHT);   // numbers line up on the right
            folders.add(cell, col, row);
        }
    }

    @Override
    public void showFileTypes(List<TypeRow> rows) {
        fileTypes.getChildren().clear();
        long max = 1;                                  // 1, not 0, so we never divide by zero
        for (TypeRow t : rows) {
            max = Math.max(max, t.documents());
        }
        int row = 0;
        for (TypeRow t : rows) {
            Label count = new Label(number(t.documents()));
            count.getStyleClass().add("type-count");
            fileTypes.add(new Label(t.extension()), 0, row);
            fileTypes.add(bar((double) t.documents() / max), 1, row);
            fileTypes.add(count, 2, row);
            GridPane.setHalignment(count, HPos.RIGHT);
            row++;
        }
    }

    // a bar that is this share of the column's width, whatever the window size
    private static Node bar(double share) {
        Region bar = new Region();
        bar.getStyleClass().add("bar");
        bar.setMaxWidth(Region.USE_PREF_SIZE);
        HBox track = new HBox(bar);
        track.setAlignment(Pos.CENTER_LEFT);
        bar.prefWidthProperty().bind(track.widthProperty().multiply(share));
        return track;
    }

    // one bar per indexing run, the last one dark; a dashed line marks a run with a note
    @Override
    public void showRuns(List<RunPoint> runs, String range) {
        runRange.setText(range);
        bars.getChildren().clear();
        days.getChildren().clear();
        long max = 1;
        for (RunPoint run : runs) {
            max = Math.max(max, run.documents());
        }
        for (int i = 0; i < runs.size(); i++) {
            RunPoint run = runs.get(i);
            Region bar = new Region();
            bar.getStyleClass().add(i == runs.size() - 1 ? "run-bar-now" : "run-bar");
            bar.setMaxSize(Double.MAX_VALUE, Region.USE_PREF_SIZE);
            StackPane cell = new StackPane(bar);
            StackPane.setAlignment(bar, Pos.BOTTOM_CENTER);
            double share = 0.96 * run.documents() / max;        // a little room on top, like the mock
            bar.prefHeightProperty().bind(cell.heightProperty().multiply(share));
            if (run.note() != null) {
                Label text = new Label(run.note());
                text.getStyleClass().add("run-flag-text");
                VBox flag = new VBox(text);
                flag.getStyleClass().add("run-flag");             // dashed left border, half a gap to the left
                flag.setMinWidth(Region.USE_PREF_SIZE);           // the text may run over the next bars
                flag.setMaxHeight(Double.MAX_VALUE);
                StackPane.setAlignment(flag, Pos.TOP_LEFT);
                cell.getChildren().add(flag);
            }
            HBox.setHgrow(cell, Priority.ALWAYS);
            cell.setPrefWidth(0);                                 // all bars share the width equally
            cell.setMinWidth(0);                                  // even the one whose note runs wider
            bars.getChildren().add(cell);

            Label day = new Label(run.day());
            day.setMaxWidth(Double.MAX_VALUE);
            day.setAlignment(Pos.CENTER);
            day.setPrefWidth(0);
            HBox.setHgrow(day, Priority.ALWAYS);
            days.getChildren().add(day);
        }
    }

    // "3 files changed since the last index"; 0 hides the note
    @Override
    public void showChanged(int files) {
        changed.setText(files + (files == 1 ? " file" : " files") + " changed since the last index");
        note.pseudoClassStateChanged(ERROR, false);
        note.setVisible(files > 0);
    }

    // a run started from here or from the Folders page: the button says what is going on
    public void setBusy(boolean busy) {
        reindex.setDisable(busy);
        reindex.setText(busy ? "Indexing…" : "Re-index now");
    }

    public void showProgress(int done, int total) {
        reindex.setText(String.format(Locale.US, "Indexing %,d of %,d", done, total));
    }

    // why Re-index did nothing, in the note next to the title
    public void showError(String text) {
        changed.setText(text);
        note.pseudoClassStateChanged(ERROR, true);
        note.setVisible(true);
    }

    public void onReindex(Runnable action) {
        reindex.setOnAction(event -> action.run());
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
