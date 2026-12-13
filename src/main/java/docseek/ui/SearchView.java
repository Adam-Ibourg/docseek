package docseek.ui;

import docseek.model.Document;
import docseek.model.Result;
import docseek.snippet.Snippet;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javafx.animation.PauseTransition;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.geometry.Bounds;
import javafx.geometry.Pos;
import javafx.scene.control.IndexRange;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.PopupWindow;
import javafx.util.Duration;

public class SearchView implements SearchScreen {

    private static final PseudoClass ERROR = PseudoClass.getPseudoClass("error");
    private static final PseudoClass FOCUSED = PseudoClass.getPseudoClass("focused");

    private static final String START_HINT =
            "Type a few words and press Enter.\nUse AND, OR, NOT, and \"quotes\" for an exact phrase.";
    private static final String NO_MATCH_HINT =
            "Nothing matched. Try fewer words, or OR instead of AND.";

    private final VBox root = new VBox();
    private final QueryField queryBox = new QueryField();     // AND / OR / NOT show as chips
    private final Label status = new Label();         // only for errors now
    private final Label count = new Label();          // "18 documents" in bold
    private final Label timing = new Label();         // "found in 4 ms"
    private final HBox found = new HBox(4, count, timing);
    private final Label ranking = new Label();        // "Ranked with TF-IDF"
    private final HBox box = new HBox(10);                // the bordered search box around the field
    private final Popup suggestPopup = new Popup();       // the suggestions under the box
    private final ListView<String> suggestList = new ListView<>();
    private final VBox suggestMenu = new VBox(suggestList, keyHints());
    private String typedNow = "";                         // the query when the suggestions came
    private final ListView<Result> results = new ListView<>();
    private final Label placeholder = new Label(START_HINT);
    private Function<Document, Snippet> snippetOf = d -> new Snippet("", List.of());
    private final ExplainView explain = new ExplainView();
    private final ProgressIndicator searching = new ProgressIndicator();      // turns while a slow search runs
    private final PauseTransition slowSearch = new PauseTransition(Duration.millis(150));
    private Function<Document, Explanation> explainOf = d -> null;
    private List<Path> roots = List.of();

    public SearchView() {
        Node magnifier = Icons.icon(Icons.SEARCH, 20);          // same icon as the rail, a bit bigger
        box.getChildren().addAll(magnifier, queryBox);
        box.getStyleClass().add("search-box");
        suggestList.getStyleClass().add("suggest-list");
        suggestList.setFixedCellSize(41);
        suggestList.setFocusTraversable(false);                 // the focus stays in the search box
        suggestList.setCellFactory(list -> suggestionCell());
        suggestList.setOnMouseClicked(event -> pick(suggestList.getSelectionModel().getSelectedItem()));
        suggestMenu.getStyleClass().addAll("root", "suggest-menu");   // root: the colour names live there
        suggestPopup.getContent().add(suggestMenu);
        suggestPopup.setAutoHide(true);                         // a click anywhere else closes it
        suggestPopup.setAnchorLocation(PopupWindow.AnchorLocation.CONTENT_TOP_LEFT);   // place the menu, not its shadow
        box.addEventFilter(KeyEvent.KEY_PRESSED, this::suggestKeys);   // the box sees keys before the field
        HBox.setHgrow(queryBox, Priority.ALWAYS);
        queryBox.focusedProperty().addListener((obs, was, now) ->
                box.pseudoClassStateChanged(FOCUSED, now));     // the box shows the focus, not the field

        count.getStyleClass().add("meta-strong");
        status.getStyleClass().add("status");
        for (Node n : List.of(found, status, ranking)) {
            n.managedProperty().bind(n.visibleProperty());      // hidden = takes no space
        }
        found.setVisible(false);                                // until the first search
        status.setVisible(false);
        ranking.setVisible(false);
        HBox meta = new HBox(18, found, status, ranking);
        meta.getStyleClass().add("meta");

        VBox bar = new VBox(12, box, meta);
        bar.getStyleClass().add("search-bar");

        results.getStyleClass().add("results");
        results.setCellFactory(list -> new ResultCell(d -> snippetOf.apply(d), () -> roots));
        results.getSelectionModel().selectedItemProperty().addListener((obs, old, chosen) -> explainSelected());
        placeholder.getStyleClass().add("placeholder");
        placeholder.setWrapText(true);
        results.setPlaceholder(placeholder);              // shown while the list is empty

        queryBox.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.DOWN && !suggestPopup.isShowing() && !results.getItems().isEmpty()) {
                results.requestFocus();                          // down arrow from the box goes into the results
                results.getSelectionModel().selectFirst();
                event.consume();
            }
        });
        results.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ESCAPE) {
                queryBox.requestFocus();                         // Esc goes back to the box
                event.consume();
            }
        });

        searching.getStyleClass().add("searching");
        searching.setVisible(false);
        searching.setMouseTransparent(true);
        slowSearch.setOnFinished(event -> searching.setVisible(true));   // fast searches never show it
        StackPane list = new StackPane(results, searching);
        HBox body = new HBox(list, explain.getRoot());          // no gap: the list's hairline is the divider
        HBox.setHgrow(list, Priority.ALWAYS);
        VBox.setVgrow(body, Priority.ALWAYS);                   // the body takes all the height left

        root.getChildren().addAll(bar, body);                   // no title, no page padding
    }

    @Override
    public void onSearch(Consumer<String> action) {
        queryBox.setOnAction(event -> {                          // fires on Enter
            suggestPopup.hide();                                 // Enter searches, the menu should not stay open
            action.accept(queryBox.query());
        });
    }

    @Override
    public void onType(Consumer<String> action) {
        queryBox.textProperty().addListener((obs, oldText, newText) -> action.accept(queryBox.query()));
    }

    @Override
    public void showSuggestions(List<String> found) {
        if (found.isEmpty() || !queryBox.isFocused()) {
            suggestPopup.hide();
            return;
        }
        typedNow = queryBox.query();
        suggestList.getItems().setAll(found);
        suggestList.getSelectionModel().selectFirst();       // Enter completes the first word, like the mock
        suggestList.setPrefHeight(found.size() * suggestList.getFixedCellSize() + 2);
        suggestMenu.setPrefWidth(box.getWidth());            // as wide as the search box
        if (!suggestPopup.isShowing()) {
            suggestMenu.getStylesheets().setAll(box.getScene().getStylesheets());   // a popup has its own scene
            Bounds under = box.localToScreen(box.getBoundsInLocal());
            suggestPopup.show(box, under.getMinX(), under.getMaxY() + 6);           // 6 px under the box
        }
    }

    // keys while the menu is open; the box keeps the focus, so typing goes on as normal
    private void suggestKeys(KeyEvent event) {
        if (!suggestPopup.isShowing()) {
            return;
        }
        int at = suggestList.getSelectionModel().getSelectedIndex();
        switch (event.getCode()) {
            case DOWN -> suggestList.getSelectionModel().select(Math.min(at + 1, suggestList.getItems().size() - 1));
            case UP -> suggestList.getSelectionModel().select(Math.max(at - 1, 0));
            case ENTER -> pick(suggestList.getSelectionModel().getSelectedItem());
            case ESCAPE -> suggestPopup.hide();
            default -> {
                return;                                      // other keys go to the box
            }
        }
        event.consume();
    }

    // one row: a small magnifier, then the suggestion
    private ListCell<String> suggestionCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(String text, boolean empty) {
                super.updateItem(text, empty);
                if (empty || text == null) {
                    setGraphic(null);
                } else {
                    HBox row = new HBox(10, Icons.icon(Icons.SEARCH, 16), suggestionText(typedNow, text));
                    row.setAlignment(Pos.CENTER_LEFT);
                    setGraphic(row);
                }
            }
        };
    }

    // what you typed in normal weight, its AND/OR/NOT as chips, then the rest of the word in bold
    private static HBox suggestionText(String typed, String suggestion) {
        String start = suggestion.startsWith(typed) ? typed : "";
        HBox parts = new HBox();
        parts.setAlignment(Pos.CENTER_LEFT);
        int last = 0;
        for (IndexRange chip : QueryChips.chipRanges(start)) {
            parts.getChildren().add(new Label(start.substring(last, chip.getStart())));
            Label word = new Label(start.substring(chip.getStart(), chip.getEnd()));
            word.getStyleClass().add("operator-chip");
            parts.getChildren().add(word);
            last = chip.getEnd();
        }
        parts.getChildren().add(new Label(start.substring(last)));
        Label rest = new Label(suggestion.substring(start.length()));
        rest.getStyleClass().add("suggest-rest");
        parts.getChildren().add(rest);
        return parts;
    }

    // last line of the menu: which keys do what
    private static HBox keyHints() {
        HBox hints = new HBox(18, hint("move", "↑", "↓"), hint("complete the word", "Enter"), hint("close", "Esc"));
        hints.getStyleClass().add("suggest-keys");
        return hints;
    }

    private static HBox hint(String text, String... keys) {
        HBox hint = new HBox(4);
        hint.setAlignment(Pos.CENTER_LEFT);
        for (String key : keys) {
            Label cap = new Label(key);
            cap.getStyleClass().add("key-cap");
            hint.getChildren().add(cap);
        }
        hint.getChildren().add(new Label(text));
        return hint;
    }

    private void pick(String text) {
        if (text != null) {
            queryBox.setQuery(text + " ");         // the space ends the word, so the menu closes
        }
        suggestPopup.hide();
    }

    @Override
    public void onOpen(Consumer<Document> action) {
        results.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {                 // double-click
                openSelected(action);
            }
        });
        results.setOnKeyPressed(event -> {
            if (event.getCode() == KeyCode.ENTER) {
                openSelected(action);
            }
        });
        explain.onOpen(() -> openSelected(action));
    }

    @Override
    public void onShowFolder(Consumer<Document> action) {
        explain.onShowFolder(() -> openSelected(action));
    }

    private void openSelected(Consumer<Document> action) {
        Result chosen = results.getSelectionModel().getSelectedItem();
        if (chosen != null) {
            action.accept(chosen.getDocument());
        }
    }

    @Override
    public void showCount(int total, long millis) {
        if (total == 0) {
            count.setText("No documents match");
            timing.setText("");
        } else {
            count.setText(total == 1 ? "1 document" : total + " documents");
            timing.setText("found in " + millis + " ms");
        }
        found.setVisible(true);
        status.setVisible(false);
    }

    @Override
    public void showRanking(String name) {
        ranking.setText("Ranked with " + name);
        ranking.setVisible(true);
    }

    @Override
    public void showError(String text) {
        doneSearching();
        status.setText(text);
        status.pseudoClassStateChanged(ERROR, true);
        status.setVisible(true);
        found.setVisible(false);
    }

    @Override
    public void showSearching() {
        status.setText("Searching…");
        status.pseudoClassStateChanged(ERROR, false);
        status.setVisible(true);
        found.setVisible(false);
        placeholder.setVisible(false);                          // the turning icon takes its place
        slowSearch.playFromStart();
    }

    private void doneSearching() {
        slowSearch.stop();
        searching.setVisible(false);
        placeholder.setVisible(true);
    }

    @Override
    public void showNote(String text) {
        doneSearching();
        placeholder.setText(START_HINT);                        // a note is never "nothing matched"
        status.setText(text);
        status.pseudoClassStateChanged(ERROR, false);
        status.setVisible(true);
        found.setVisible(false);
    }

    @Override
    public void showResults(List<Result> found, Function<Document, Snippet> snippetOf,
                            Function<Document, Explanation> explainOf) {
        doneSearching();
        this.snippetOf = snippetOf;
        this.explainOf = explainOf;
        results.getItems().setAll(found);   // clears the selection too
        if (!found.isEmpty()) {
            results.getSelectionModel().selectFirst();   // the explain panel opens on the best result
        }
        placeholder.setText(found.isEmpty() ? NO_MATCH_HINT : START_HINT);
    }

    // the indexed folders, so results can say "docseek / src / index"
    public void showRoots(List<Path> folders) {
        roots = List.copyOf(folders);
        results.refresh();
        explainSelected();                  // the panel's place line uses the roots too
    }

    private void explainSelected() {
        Result chosen = results.getSelectionModel().getSelectedItem();
        if (chosen == null) {
            explain.hide();
        } else {
            Document doc = chosen.getDocument();
            explain.show(doc, explainOf.apply(doc), Places.place(doc.path(), roots),
                    results.getSelectionModel().getSelectedIndex() + 1);
        }
    }

    public void focus() {
        queryBox.requestFocus();
    }

    public Parent getRoot() {
        return root;
    }
}
