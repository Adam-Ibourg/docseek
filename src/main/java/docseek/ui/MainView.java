package docseek.ui;

import docseek.index.IndexStats;
import docseek.model.Document;
import docseek.model.Result;
import docseek.snippet.Snippet;
import docseek.snippet.Span;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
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

    public MainView() {
        Label logo = new Label("DocSeek");
        logo.getStyleClass().add("logo");

        SearchView searchView = new SearchView();
        List<Result> fakeResults = List.of(                      // fake data until the engine is wired in
                new Result(new Document(1, "C:/notes/M111/inverted-index.md", ""), 7.42),
                new Result(new Document(2, "C:/notes/M114/search-engines.txt", ""), 3.71),
                new Result(new Document(3, "C:/code/docseek/Searcher.java", ""), 2.47));
        searchView.showResults(fakeResults, doc -> switch (doc.id()) {
            case 1 -> new Snippet("an inverted index maps each word to the documents that contain it",
                    List.of(new Span(3, 11), new Span(12, 17)));
            case 2 -> new Snippet("search engines rank pages with an inverted index",
                    List.of(new Span(34, 42), new Span(43, 48)));
            default -> new Snippet("builds the index from every file in the folder",
                    List.of(new Span(11, 16)));
        }, doc -> fakeExplain(doc.id()));
        searchView.showRoots(List.of(Path.of("C:/notes/M111"), Path.of("C:/notes/M114"), Path.of("C:/code/docseek")));
        searchView.showRanking("TF-IDF");                        // fake until the engine is wired in
        searchView.showCount(fakeResults.size(), 4);
        ToggleButton search = navButton("Search", Icons.SEARCH, searchView.getRoot());
        search.addEventHandler(ActionEvent.ACTION,
                event -> Platform.runLater(searchView::focus));   // caret in the box once the page is on screen
        FoldersView foldersView = new FoldersView();
        List<Path> fakeFolders = List.of(Path.of("C:/notes/M111"), Path.of("C:/notes/M114"),
                Path.of("C:/code/docseek"), Path.of("D:/exams/2025"));   // fake until the engine is wired in
        foldersView.showFolders(fakeFolders);
        foldersView.showCounts(Map.of(fakeFolders.get(0), 644L, fakeFolders.get(1), 418L, fakeFolders.get(2), 186L));
        ToggleButton folders = navButton("Folders", Icons.FOLDER, foldersView.getRoot());
        StatsView statsView = new StatsView();
        IndexStats fakeTotals = new IndexStats(1248, 38412, 412.3);
        statsView.show(fakeTotals);
        statsView.showFolders(List.of(
                new FolderRow("M111 notes", 644, 19207, 388),
                new FolderRow("M114 reading", 418, 14982, 471),
                new FolderRow("docseek repo", 186, 6145, 362)),
                fakeTotals);   // fake data until Adam exposes it
        statsView.showFileTypes(List.of(
                new TypeRow(".md", 512), new TypeRow(".txt", 401),
                new TypeRow(".java", 236), new TypeRow(".html", 99)));
        statsView.showRuns(List.of(                              // fake until runs are saved in the database
                new RunPoint("Nov 18", 475, null), new RunPoint("21", 512, null), new RunPoint("25", 549, null),
                new RunPoint("28", 574, null), new RunPoint("Dec 2", 649, null),
                new RunPoint("5", 1061, "docseek repo added"), new RunPoint("8", 1098, null),
                new RunPoint("11", 1123, null), new RunPoint("13", 1248, null)), "Nov 18 to Dec 13");
        statsView.showChanged(3);                                // fake until change detection is wired
        ToggleButton stats = navButton("Stats", Icons.STATS, statsView.getRoot());
        SettingsView settingsView = new SettingsView();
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

        showIndexedFolders(List.of("M111 notes", "M114 reading", "docseek repo"));   // fake until wired
        showFooter("1,248 documents ready\nUpdated 2 minutes ago");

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

    private static Explanation fakeExplain(int id) {          // fake until the engine is wired in
        Explanation.Row inverted = new Explanation.Row("inverted", 4.10 / id, 3, 41);
        Explanation.Row index = new Explanation.Row("index", 3.32 / id, 4, 612);
        return new Explanation(List.of(inverted, index), inverted.points() + index.points(), 1248);
    }

    public Parent getRoot() {
        return root;
    }
}
