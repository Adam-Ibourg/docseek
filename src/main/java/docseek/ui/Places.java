package docseek.ui;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

// how a result says where its file lives, without any screen so it can be tested on its own
final class Places {

    private Places() {
    }

    // "docseek / src / index": the indexed folder, then the subfolders down to the file
    static String place(Path file, List<Path> roots) {
        Path dir = file.getParent();
        for (Path root : roots) {
            if (dir.startsWith(root)) {
                List<String> parts = new ArrayList<>();
                parts.add(root.getFileName() == null ? root.toString() : root.getFileName().toString());
                for (Path part : root.relativize(dir)) {
                    if (!part.toString().isEmpty()) {     // relativize gives "" when dir is the root itself
                        parts.add(part.toString());
                    }
                }
                return String.join(" / ", parts);
            }
        }
        return dir.toString();                           // not under a known root: the full folder
    }
}
