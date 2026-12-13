package docseek.ui;

// one indexing run for the chart: its day, how many documents after it, and a note like "docseek repo added"
public record RunPoint(String day, long documents, String note) {}
