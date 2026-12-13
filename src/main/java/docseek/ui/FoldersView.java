package docseek.ui;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;

// the Folders page: the folders to index, a progress card while indexing, and a status line after
public class FoldersView implements FoldersScreen {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");

    private final VBox page = new VBox();
    private final ScrollPane root = new ScrollPane(page);
    private final Button add = new Button("Add folder");
    private final Button index = new Button("Index now");
    private final VBox runCard = new VBox();
    private final Label done = new Label();
    private final Label total = new Label();
    private final ProgressBar progress = new ProgressBar(0);
    private final Label reading = new Label();
    private final Label status = new Label();
    private final Label folderCount = new Label();
    private final GridPane table = new GridPane();
    private List<Path> folders = List.of();
    private Map<Path, Long> counts = Map.of();
    private Consumer<Path> removeAction = path -> { };
    private boolean busy;

    public FoldersView() {
        Label title = new Label("Folders to index");
        title.getStyleClass().add("stats-title");
        Label subtitle = new Label("DocSeek reads every .txt, .md, .java and .html file inside these folders.");
        subtitle.getStyleClass().add("stats-subtitle");
        add.setGraphic(Icons.icon(Icons.PLUS, 16));
        add.getStyleClass().add("outline");
        index.getStyleClass().add("primary");
        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);
        HBox header = new HBox(new VBox(title, subtitle), push, new HBox(10, add, index));
        header.getStyleClass().add("stats-header");

        Label runTitle = new Label("Indexing your folders");
        runTitle.getStyleClass().add("panel-title");
        done.getStyleClass().add("run-done");
        HBox count = new HBox(done, total);
        count.setAlignment(Pos.BASELINE_RIGHT);
        Region runPush = new Region();
        HBox.setHgrow(runPush, Priority.ALWAYS);
        HBox runTop = new HBox(runTitle, runPush, count);
        runTop.setAlignment(Pos.BASELINE_LEFT);
        progress.setMaxWidth(Double.MAX_VALUE);
        reading.getStyleClass().add("run-file");
        runCard.getChildren().addAll(runTop, progress, reading);
        runCard.getStyleClass().add("run-card");

        status.getStyleClass().add("status");

        table.getStyleClass().add("stats-table");
        ColumnConstraints name = new ColumnConstraints();
        name.setPercentWidth(27);
        ColumnConstraints location = new ColumnConstraints();
        location.setHgrow(Priority.ALWAYS);
        table.getColumnConstraints().addAll(name, location, new ColumnConstraints(130), new ColumnConstraints(120));
        Label panelTitle = new Label("Your folders");
        panelTitle.getStyleClass().add("panel-title");
        folderCount.getStyleClass().add("panel-aside");
        Region panelPush = new Region();
        HBox.setHgrow(panelPush, Priority.ALWAYS);
        HBox panelHead = new HBox(panelTitle, panelPush, folderCount);
        panelHead.getStyleClass().add("panel-head");
        VBox panel = new VBox(panelHead, table);
        panel.getStyleClass().add("stats-panel");

        Label hint = new Label("Removing a folder takes its files out of the results the next time you index. "
                + "The files on your disk are never touched.");
        hint.getStyleClass().add("folders-hint");
        hint.setWrapText(true);

        for (Region node : List.of(runCard, status)) {
            node.managedProperty().bind(node.visibleProperty());   // hidden = takes no space
            node.setVisible(false);
        }
        page.getChildren().addAll(header, runCard, status, panel, hint);
        page.getStyleClass().add("folders-page");
        root.setFitToWidth(true);
        showFolders(List.of());
    }

    @Override
    public void onAdd(Consumer<Path> action) {
        add.setOnAction(event -> {
            DirectoryChooser chooser = new DirectoryChooser();
            chooser.setTitle("Choose a folder to index");
            File folder = chooser.showDialog(root.getScene().getWindow());
            if (folder != null) {                          // null when the user cancels
                action.accept(folder.toPath());
            }
        });
    }

    @Override
    public void onRemove(Consumer<Path> action) {
        removeAction = action;                             // each row's Remove link calls it with its folder
    }

    @Override
    public void onIndex(Runnable action) {
        index.setOnAction(event -> action.run());
    }

    @Override
    public void showFolders(List<Path> list) {
        folders = List.copyOf(list);
        redraw();
    }

    // documents per folder, from the index; a folder without a count is "not indexed"
    public void showCounts(Map<Path, Long> documents) {
        counts = Map.copyOf(documents);
        redraw();
    }

    private void redraw() {
        table.getChildren().clear();
        folderCount.setText(folders.size() == 1 ? "1 folder" : folders.size() + " folders");
        addRow(0, List.of("table-head"), "Folder", "Location", "Documents", null);
        for (int i = 0; i < folders.size(); i++) {
            Path folder = folders.get(i);
            Long count = counts.get(folder);
            List<String> styles = new ArrayList<>(List.of("table-cell"));
            if (count == null) {
                styles.add("new-row");                     // amber: added but not indexed yet
            }
            if (i == folders.size() - 1) {
                styles.add("last-row");                    // the panel's border closes the table
            }
            addRow(i + 1, styles, name(folder), folder.toString(),
                    count == null ? "not indexed" : String.format(Locale.US, "%,d", count), folder);
        }
        if (folders.isEmpty()) {
            Label none = new Label("No folders yet. Click Add folder to pick one.");
            none.getStyleClass().addAll("table-cell", "last-row");
            none.setMaxWidth(Double.MAX_VALUE);
            table.add(none, 0, 1, 4, 1);
        }
    }

    private void addRow(int row, List<String> styles, String name, String location, String docs, Path folder) {
        String[] texts = {name, location, docs};
        for (int col = 0; col < texts.length; col++) {
            Label cell = new Label(texts[col]);
            cell.getStyleClass().addAll(styles);
            cell.getStyleClass().add(col == 2 ? "margin-cell" : col == 1 ? "path-cell" : "plain-cell");
            cell.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);   // fill the cell so the lines join up
            cell.setAlignment(col == 2 ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
            table.add(cell, col, row);
        }
        HBox action = new HBox();
        action.getStyleClass().addAll(styles);
        action.getStyleClass().add("link-cell");
        action.setMaxHeight(Double.MAX_VALUE);
        if (folder != null) {
            Hyperlink remove = new Hyperlink("Remove");
            remove.getStyleClass().add("remove-link");
            remove.setDisable(busy);
            remove.setOnAction(event -> removeAction.accept(folder));
            action.getChildren().add(remove);
        }
        table.add(action, 3, row);
    }

    // the folder's own name, or the whole path for a drive like D:\
    private static String name(Path folder) {
        return folder.getFileName() == null ? folder.toString() : folder.getFileName().toString();
    }

    @Override
    public void showProgress(int doneFiles, int totalFiles, Path file) {
        progress.setProgress((double) doneFiles / totalFiles);
        done.setText(String.format(Locale.US, "%,d", doneFiles));
        total.setText(String.format(Locale.US, " of %,d files", totalFiles));
        reading.setText("Reading " + Places.place(file, folders) + " / " + file.getFileName());
    }

    @Override
    public void showDone(String text) {
        showStatus(text, false);
    }

    @Override
    public void showError(String text) {
        showStatus(text, true);
    }

    @Override
    public void setBusy(boolean busy) {
        this.busy = busy;
        add.setDisable(busy);
        index.setDisable(busy);
        runCard.setVisible(busy);
        if (busy) {
            status.setVisible(false);
            progress.setProgress(ProgressBar.INDETERMINATE_PROGRESS);   // moving bar until the first file
            done.setText("");
            total.setText("Finding files…");
            reading.setText("");
        }
        redraw();                                          // Remove links follow the busy state
    }

    private void showStatus(String text, boolean error) {
        status.setText(text);
        status.pseudoClassStateChanged(ERROR, error);
        status.setVisible(true);
    }

    public Parent getRoot() {
        return root;
    }
}
