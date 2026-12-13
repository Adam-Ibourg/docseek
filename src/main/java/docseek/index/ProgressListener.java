package docseek.index;

import java.nio.file.Path;

public interface ProgressListener {
    void onProgress(int done, int total, Path file);
}
