package docseek.model;



import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Posting {
    private final  Document document;
    private final List<Integer> positions;

    public  Posting(Document document, List<Integer> positions ) {
        if(document==null) throw new NullPointerException();
        this.document = document;
        this.positions =  Collections.unmodifiableList(new ArrayList<>(positions));

    }
    public int tf(){
        return positions.size();
    }

    public Document getDocument() {
        return document;
    }
    public List<Integer> getPositions() {
        return positions;
    }
}
