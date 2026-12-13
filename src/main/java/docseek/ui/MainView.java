package docseek.ui;

import docseek.index.IndexStats;
import java.util.List;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class MainView {

    private final BorderPane root = new BorderPane();
    private final ToggleGroup nav = new ToggleGroup();

    public MainView() {
        Label logo = new Label("DocSeek");
        logo.getStyleClass().add("logo");

        ToggleButton search = navButton("Search", new Label("Search comes here"));
        ToggleButton folders = navButton("Folders", new Label("Folders come here"));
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
        ToggleButton stats = navButton("Stats", statsView.getRoot());

        VBox rail = new VBox(logo, search, folders, stats);
        rail.getStyleClass().add("rail");
        root.setLeft(rail);

        search.fire();   // open on the Search page
    }

    private ToggleButton navButton(String text, Node page) {
        ToggleButton button = new ToggleButton(text);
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
