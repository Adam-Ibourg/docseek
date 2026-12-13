package docseek.snippet;

import java.util.List;

public record Snippet(String text, List<Span> highlights) {}