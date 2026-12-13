package docseek.index;

import java.nio.file.Path;
import java.util.*;
import docseek.model.Document;
import java.util.stream.Collectors;

public interface IndexManager {
    void indexFolders(List<Path> folders, ProgressListener listener);
    InvertedIndex index();
    IndexStats stats();

    // files that are new, edited or gone since the last run; a manager that can't tell says 0
    default int changedFiles(List<Path> folders) {
        return 0;
    }

    // one entry per given folder, subfolders included
    default Map<Path, IndexStats> folderStats(List<Path> folders) {
        Map<Path, IndexStats> result = new LinkedHashMap<>();
        for (Path folder : folders) {
            Path root = folder.toAbsolutePath().normalize();
            Set<Document> inside = index().allDocuments().stream()
                    .filter(d -> d.path().toAbsolutePath().normalize().startsWith(root))
                    .collect(Collectors.toSet());
            // a term counts once, however many of the folder's files have it
            long terms = index().terms().stream()
                    .filter(t -> index().get(t).stream()
                            .anyMatch(p -> inside.contains(p.getDocument())))
                    .count();
            double average = inside.stream()
                    .mapToInt(d -> index().docLength(d)).average().orElse(0);
            result.put(folder, new IndexStats(inside.size(), terms, average));
        }
        return result;
    }

    // number of documents per file extension, e.g. "txt" -> 12
    default Map<String, Long> extensionCounts() {
        return index().allDocuments().stream()
                .map(d -> d.path().getFileName().toString())
                .collect(Collectors.groupingBy(
                        name -> name.substring(name.lastIndexOf('.') + 1)
                                .toLowerCase(Locale.ROOT),
                        TreeMap::new,
                        Collectors.counting()));
    }

}