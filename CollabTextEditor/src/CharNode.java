import java.util.ArrayList;
import java.util.List;

public class CharNode {
    int uId; //user id only 1-4
    long timestamp;
    String id; //userId + timestamp
    String pId;
    char letter;
    boolean deleted = false;
    boolean bold = false;
    boolean italic = false;
    List<CharNode> children = new ArrayList<CharNode>();

    public CharNode(int uId, String parentId, char l ){ //uId is just the number (1-4) without timestamp
        this.uId = uId;
        timestamp = System.currentTimeMillis();
        id = uId + ":" + timestamp;
        pId=parentId;
        letter=l;
    }
    public CharNode(){ //default constructor for root
        uId = -1;
        timestamp = -1;
        id = "-1";
        pId = null;
        letter = '\0';
    }
}
