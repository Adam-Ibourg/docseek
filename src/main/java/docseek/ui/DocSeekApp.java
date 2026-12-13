package docseek.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.text.Font;
import javafx.stage.Stage;

public class DocSeekApp extends Application {

    @Override
    public void start(Stage stage) {
        loadFonts();

        Scene scene = new Scene(new MainView().getRoot(), 1440, 900);
        scene.getStylesheets().add(getClass().getResource("booklet.css").toExternalForm());

        stage.setTitle("DocSeek");
        stage.setMinWidth(1024);
        stage.setMinHeight(680);
        stage.setMaximized(true);
        stage.setScene(scene);
        stage.show();
    }

    private void loadFonts() {
        Font.loadFont(getClass().getResourceAsStream("fonts/AtkinsonHyperlegible-Regular.ttf"), 15);
        Font.loadFont(getClass().getResourceAsStream("fonts/AtkinsonHyperlegible-Bold.ttf"), 15);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
