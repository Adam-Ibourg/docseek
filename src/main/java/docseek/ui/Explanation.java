package docseek.ui;

import java.util.List;

// what the explain panel shows for one result, worked out by the controller
record Explanation(List<Row> rows, double total, long documents) {

    // one word of the query: "inverted", 2.67 points, 3 times here, in 41 documents
    record Row(String word, double points, long timesHere, long documentsWith) {
    }
}
