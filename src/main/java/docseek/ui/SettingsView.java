package docseek.ui;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import javafx.css.PseudoClass;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

// the Settings page: ranking, light or dark, and which file types to index
public class SettingsView {

    private static final PseudoClass CHOSEN = PseudoClass.getPseudoClass("chosen");

    private final VBox page = new VBox();
    private final ScrollPane root = new ScrollPane(page);
    private final ToggleGroup ranking = new ToggleGroup();
    private final RadioButton tfidf = new RadioButton();
    private final RadioButton bm25 = new RadioButton();
    private final ToggleGroup theme = new ToggleGroup();
    private final ToggleButton light = new ToggleButton("Light");
    private final ToggleButton dark = new ToggleButton("Dark");
    private final List<CheckBox> types = List.of(new CheckBox(".txt"), new CheckBox(".md"),
            new CheckBox(".java"), new CheckBox(".html"));
    private final Label typesOn = new Label();
    private final Button clear = new Button("Clear index…");
    private Runnable clearAction = () -> { };

    public SettingsView() {
        Label title = new Label("Settings");
        title.getStyleClass().add("stats-title");
        Label subtitle = new Label("Changes apply to the next search. File types apply the next time you index.");
        subtitle.getStyleClass().add("stats-subtitle");
        HBox header = new HBox(new VBox(title, subtitle));
        header.getStyleClass().add("stats-header");

        Label lead = new Label("How DocSeek decides which file comes first.");
        lead.getStyleClass().add("settings-lead");
        HBox choices = new HBox(14,
                choice(tfidf, "TF-IDF", "Points for each time a word shows up, and more points "
                        + "when the word is rare across your documents."),
                choice(bm25, "BM25", "Like TF-IDF, but repeating a word stops paying off after a while, "
                        + "and long files don't win just by being long."));
        tfidf.setSelected(true);

        light.getStyleClass().add("left");                     // round corners on the outside only
        dark.getStyleClass().add("right");
        light.setToggleGroup(theme);
        dark.setToggleGroup(theme);
        light.setSelected(true);
        keepOneSelected(theme);
        HBox segments = new HBox(light, dark);
        segments.getStyleClass().add("segments");
        HBox themeLine = new HBox(segments);                   // keeps the toggle at its own width

        HBox typeChips = new HBox(12);
        for (CheckBox type : types) {
            type.getStyleClass().add("type-chip");
            type.setSelected(true);                             // the crawler reads all four today
            type.selectedProperty().addListener((obs, was, now) -> countTypes());
            typeChips.getChildren().add(type);
        }
        countTypes();

        Label clearLead = new Label("Delete the index, the run history and your folder list. "
                + "Your files on disk are never touched.");
        clearLead.getStyleClass().add("settings-lead");
        clearLead.setWrapText(true);
        clear.getStyleClass().addAll("outline", "danger");
        clear.setOnAction(event -> confirmClear());
        HBox clearLine = new HBox(clear);                       // keeps the button at its own width

        Label saved = new Label("Index saved in docseek.db");
        saved.getStyleClass().add("settings-foot");
        VBox column = new VBox(
                panel("Ranking", null, new VBox(lead, choices)),
                panel("Appearance", null, themeLine),
                panel("File types to index", typesOn, typeChips),
                panel("Index", null, new VBox(clearLead, clearLine)),
                saved);
        column.getStyleClass().add("settings-column");

        page.getChildren().addAll(header, column);
        page.getStyleClass().add("folders-page");
        root.setFitToWidth(true);
    }

    // a card with a radio dot, a bold name and one line on how it ranks; the whole card is clickable
    private HBox choice(RadioButton radio, String name, String text) {
        radio.setToggleGroup(ranking);
        Label title = new Label(name);
        title.getStyleClass().add("choice-title");
        Label about = new Label(text);
        about.getStyleClass().add("choice-text");
        about.setWrapText(true);
        VBox words = new VBox(4, title, about);
        HBox.setHgrow(words, Priority.ALWAYS);
        HBox card = new HBox(10, radio, words);
        card.getStyleClass().add("choice");
        card.setOnMouseClicked(event -> radio.setSelected(true));
        radio.selectedProperty().addListener((obs, was, now) -> card.pseudoClassStateChanged(CHOSEN, now));
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setPrefWidth(0);                                   // both cards share the width equally
        return card;
    }

    // bordered panel like on the Stats page: bold title, small text on the right, then the content
    private static VBox panel(String title, Label aside, Node content) {
        Label name = new Label(title);
        name.getStyleClass().add("panel-title");
        Region push = new Region();
        HBox.setHgrow(push, Priority.ALWAYS);
        HBox head = new HBox(name, push);
        if (aside != null) {
            aside.getStyleClass().add("panel-aside");
            head.getChildren().add(aside);
        }
        head.getStyleClass().add("panel-head");
        VBox inside = new VBox(content);
        inside.getStyleClass().add("panel-inside");
        VBox panel = new VBox(head, inside);
        panel.getStyleClass().add("stats-panel");
        return panel;
    }

    // clicking the selected toggle again would leave none selected; put it back
    private static void keepOneSelected(ToggleGroup group) {
        group.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now == null) {
                old.setSelected(true);
            }
        });
    }

    private void countTypes() {
        typesOn.setText(chosenTypes().size() + " of " + types.size() + " on");
    }

    private Set<String> chosenTypes() {
        Set<String> on = new LinkedHashSet<>();
        for (CheckBox type : types) {
            if (type.isSelected()) {
                on.add(type.getText());
            }
        }
        return on;
    }

    public void showRanking(String name) {
        (name.equals("BM25") ? bm25 : tfidf).setSelected(true);
    }

    public void onRanking(Consumer<String> action) {        // "TF-IDF" or "BM25"
        ranking.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now != null) {
                action.accept(now == bm25 ? "BM25" : "TF-IDF");
            }
        });
    }

    public void showTheme(String name) {
        (name.equals("Dark") ? dark : light).setSelected(true);
    }

    public void onTheme(Consumer<String> action) {          // "Light" or "Dark"
        theme.selectedToggleProperty().addListener((obs, old, now) -> {
            if (now != null) {
                action.accept(((ToggleButton) now).getText());
            }
        });
    }

    public void showFileTypes(Set<String> on) {
        for (CheckBox type : types) {
            type.setSelected(on.contains(type.getText()));
        }
    }

    public void onFileTypes(Consumer<Set<String>> action) {
        for (CheckBox type : types) {
            type.selectedProperty().addListener((obs, was, now) -> action.accept(chosenTypes()));
        }
    }

    public void onClearIndex(Runnable action) {
        clearAction = action;
    }

    // nothing is deleted until the user says yes
    private void confirmClear() {
        ButtonType yes = new ButtonType("Clear index", ButtonBar.ButtonData.OK_DONE);
        ButtonType no = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION,
                "This deletes the index, the run history and your folder list from docseek.db. "
                        + "Your files on disk are not touched.", yes, no);
        alert.setTitle("Clear index");
        alert.setHeaderText("Clear the whole index?");
        alert.setGraphic(null);                                 // no blue question mark, the title says it
        alert.initOwner(root.getScene().getWindow());
        DialogPane pane = alert.getDialogPane();
        pane.getStylesheets().setAll(root.getScene().getStylesheets());   // a dialog has its own scene
        pane.getStyleClass().add("confirm");
        pane.lookupButton(yes).getStyleClass().addAll("primary", "danger");
        pane.lookupButton(no).getStyleClass().add("outline");
        alert.setOnHidden(event -> {
            if (alert.getResult() == yes) {
                clearAction.run();
            }
        });
        alert.show();                                           // not showAndWait: that fails if opened mid-animation
    }

    public Parent getRoot() {
        return root;
    }
}
