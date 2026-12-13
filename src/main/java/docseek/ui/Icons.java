package docseek.ui;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.shape.SVGPath;

// outline icons, drawn from SVG path text on a 24x24 grid
final class Icons {

    static final String SEARCH = "M18 11a7 7 0 1 1-14 0a7 7 0 1 1 14 0M20 20l-4-4";
    static final String FOLDER = "M3 7h7l2 2h9v10H3z";
    static final String STATS = "M5 20V10M12 20V4M19 20v-7";
    static final String PLUS = "M12 5v14M5 12h14";
    static final String SETTINGS = "M15 12a3 3 0 1 1-6 0a3 3 0 1 1 6 0M12 3v3M12 18v3M3 12h3M18 12h3";

    private Icons() {
    }

    // a 24x24 outline icon drawn at 18 px
    static Node icon(String path) {
        return icon(path, 18);
    }

    static Node icon(String path, double size) {
        SVGPath svg = new SVGPath();
        svg.setContent(path);
        svg.getStyleClass().add("icon");
        svg.setScaleX(size / 24);
        svg.setScaleY(size / 24);
        return new Group(svg);           // a Group takes the scaled size, so the text lines up
    }
}
