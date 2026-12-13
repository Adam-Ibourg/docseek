package docseek.ui;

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
        ToggleButton stats = navButton("Stats", new Label("Your index at a glance"));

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
