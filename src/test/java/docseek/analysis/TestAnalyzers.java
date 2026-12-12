package docseek.analysis;

public final class TestAnalyzers {
    private TestAnalyzers() {}

    public static Analyzer standard() {
        return new StandardAnalyzer(
                new SimpleTokenizer(), new StopwordFilter(), new PorterStemmer());
    }
}