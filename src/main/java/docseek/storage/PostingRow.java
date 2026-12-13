package docseek.storage;

import java.util.List;

public record PostingRow(int termId, int docId, List<Integer> positions) {}