package docseek.ui;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class DocSeekApp extends Application {

    @Override
    public void start(Stage stage) {
        Label hello = new Label("DocSeek is starting");
        StackPane root = new StackPane(hello);

        Scene scene = new Scene(root, 1280, 800);

        stage.setTitle("DocSeek");
        stage.setMinWidth(1024);
        stage.setMinHeight(680);
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
