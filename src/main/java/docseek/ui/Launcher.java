package docseek.ui;

import javafx.application.Application;

/** Main class of the jar. Java refuses to start a jar whose main class extends Application without the JavaFX modules, this one doesn't. */
public final class Launcher {

    private Launcher() {
    }

    public static void main(String[] args) {
        Application.launch(DocSeekApp.class, args);
    }
}
