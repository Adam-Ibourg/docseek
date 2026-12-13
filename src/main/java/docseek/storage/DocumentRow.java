package docseek.storage;

import docseek.model.Document;

public record DocumentRow(Document document, long size, long lastModified, int length) {}