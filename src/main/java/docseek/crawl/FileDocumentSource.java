package docseek.crawl;

import docseek.crawl.extract.ExtractorFactory;
import docseek.crawl.extract.TextExtractor;
import docseek.model.Document;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FileDocumentSource {

    private final Crawler crawler;
    private final ExtractorFactory factory;

    public FileDocumentSource(Crawler crawler, ExtractorFactory factory) {
        this.crawler = crawler;
        this.factory = factory;
    }

    public List<Document> load(List<Path> folders) {
        List<Document> documents = new ArrayList<>();
        for (Path file : crawler.crawl(folders)) {
            Optional<TextExtractor> extractor = factory.forFile(file);
            if (extractor.isEmpty()) continue;
            try {
                String text = extractor.get().extract(file);
                documents.add(new Document(documents.size() + 1, file.toString(), text));
            } catch (IOException e) {
                System.err.println("Skipped " + file + ": " + e);
            }
        }
        return documents;
    }
}