package docseek.model;



public class Result implements Comparable<Result> {
    private final Document document;
    private final double score;
    public Result(Document document, double score){

        this.document = document;
        this.score = score;
    }

    public Document getDocument(){
        return document;
    }

    public double getScore(){
        return score;
    }

    @Override
    public int compareTo(Result o) {
        return Double.compare(o.score,score);
    }
}
