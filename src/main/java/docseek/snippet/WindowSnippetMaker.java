package docseek.snippet;

import docseek.analysis.Analyzer;
import docseek.model.Document;
import docseek.model.Token;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

public class WindowSnippetMaker implements SnippetMaker {

    private static final int WINDOW = 30;
    private static final Pattern WORD = Pattern.compile("\\p{L}+");

    private final Analyzer analyzer;

    public WindowSnippetMaker(Analyzer analyzer) {
        this.analyzer = analyzer;
    }

    private record Word(int start, int end, String term) {}

    public Snippet make(Document d, List<String> queryTerms) {
        List<Word> words = findWords(d.text(), Set.copyOf(queryTerms));
        if (words.isEmpty()) return new Snippet("", List.of());

        int start = bestStart(words);
        int end = Math.min(start + WINDOW, words.size());
        return cut(d.text(), words.subList(start, end));
    }

    // keeps each word's place in the original text and analyzes it to compare
    private List<Word> findWords(String text, Set<String> terms) {
        List<Word> words = new ArrayList<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            String term = analyzer.analyze(m.group()).stream()
                    .map(Token::term)
                    .filter(terms::contains)
                    .findFirst()
                    .orElse(null);
            words.add(new Word(m.start(), m.end(), term));
        }
        return words;
    }

    // highlight positions are shifted to start from the snippet not the document
    private Snippet cut(String text, List<Word> window) {
        int from = window.get(0).start();
        int to = window.get(window.size() - 1).end();
        List<Span> highlights = window.stream()
                .filter(w -> w.term() != null)
                .map(w -> new Span(w.start() - from, w.end() - from))
                .toList();
        return new Snippet(text.substring(from, to), highlights);
    }

    // slides a window over the document and keeps the highest scoring one
    private int bestStart(List<Word> words) {
        int best = 0;
        int bestScore = 0;
        for (int i = 0; i + WINDOW <= words.size(); i++) {
            int score = score(words.subList(i, i + WINDOW));
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        return bestScore == 0 ? 0 : center(words, best);
    }

    // different terms count more than the same term repeated
    private int score(List<Word> window) {
        List<String> hits = window.stream().map(Word::term).filter(Objects::nonNull).toList();
        int different = (int) hits.stream().distinct().count();
        return different * (WINDOW + 1) + hits.size();
    }

    // moves the window so the matches sit in the middle, not at the edge
    private int center(List<Word> words, int start) {
        int[] hits = IntStream.range(start, start + WINDOW)
                .filter(i -> words.get(i).term() != null)
                .toArray();
        int spare = WINDOW - (hits[hits.length - 1] - hits[0] + 1);
        return Math.max(0, Math.min(hits[0] - spare / 2, words.size() - WINDOW));
    }
}