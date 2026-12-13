package docseek.ui;

import java.util.List;
import java.util.prefs.Preferences;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final ToggleGroup nav = new ToggleGroup();
    private final VBox indexed = new VBox();
    private final Label foot = new Label();
    private final Preferences prefs = Preferences.userNodeForPackage(MainView.class);   // remembers the theme
    private String theme = "Light";
    private Runnable onStatsShown = () -> { };

    public MainView(SearchView searchView, FoldersView foldersView, StatsView statsView, SettingsView settingsView) {
        Label logo = new Label("DocSeek");
        logo.getStyleClass().add("logo");

        ToggleButton search = navButton("Search", Icons.SEARCH, searchView.getRoot());
        search.addEventHandler(ActionEvent.ACTION,
                event -> Platform.runLater(searchView::focus));   // caret in the box once the page is on screen
        ToggleButton folders = navButton("Folders", Icons.FOLDER, foldersView.getRoot());
        ToggleButton stats = navButton("Stats", Icons.STATS, statsView.getRoot());
        stats.addEventHandler(ActionEvent.ACTION, event -> onStatsShown.run());   // fresh numbers each visit
        settingsView.onTheme(this::applyTheme);
        settingsView.showTheme(prefs.get("theme", "Light"));    // the theme picked last time
        root.sceneProperty().addListener((obs, old, scene) -> {
            if (scene != null) {
                Platform.runLater(() -> applyTheme(theme));     // after the app adds booklet.css
            }
        });
        ToggleButton settings = navButton("Settings", Icons.SETTINGS, settingsView.getRoot());

        Label indexedTitle = new Label("Indexed folders");
        indexedTitle.getStyleClass().add("rail-title");
        indexed.getChildren().add(indexedTitle);                 // the folder names come in showIndexedFolders
        indexed.getStyleClass().add("rail-folders");
        indexed.managedProperty().bind(indexed.visibleProperty());
        indexed.visibleProperty().bind(stats.selectedProperty().or(folders.selectedProperty()));   // like the mocks

        foot.getStyleClass().add("rail-foot");
        foot.setMaxWidth(Double.MAX_VALUE);
        Region push = new Region();
        VBox.setVgrow(push, Priority.ALWAYS);                    // pushes the footer to the bottom

        VBox rail = new VBox(logo, search, folders, stats, settings, indexed, push, foot);
        rail.getStyleClass().add("rail");
        root.setLeft(rail);

        search.fire();   // open on the Search page
    }

    // dark = booklet-dark.css on top of booklet.css; it only changes the colour names
    private void applyTheme(String name) {
        theme = name;
        prefs.put("theme", name);
        Scene scene = root.getScene();
        if (scene == null) {
            return;                                              // the scene listener applies it later
        }
        String dark = MainView.class.getResource("booklet-dark.css").toExternalForm();
        scene.getStylesheets().remove(dark);
        if (name.equals("Dark")) {
            scene.getStylesheets().add(dark);                    // last, so its colours win
        }
    }

    public void showIndexedFolders(List<String> names) {
        indexed.getChildren().remove(1, indexed.getChildren().size());   // keep the title
        for (String name : names) {
            Label folder = new Label(name);
            folder.getStyleClass().add("rail-folder");
            indexed.getChildren().add(folder);
        }
    }

    public void onStatsShown(Runnable action) {
        onStatsShown = action;
    }

    public void showFooter(String text) {
        foot.setText(text);
    }

    private ToggleButton navButton(String text, String icon, Node page) {
        ToggleButton button = new ToggleButton(text);
        button.setGraphic(Icons.icon(icon));
        button.setToggleGroup(nav);
        button.getStyleClass().add("nav");
        button.setMaxWidth(Double.MAX_VALUE);
        button.setOnAction(event -> {
            button.setSelected(true);   // clicking the current page keeps it selected
            root.setCenter(page);
        });
        return button;
    }

    public Parent getRoot() {
        return root;
    }
}
