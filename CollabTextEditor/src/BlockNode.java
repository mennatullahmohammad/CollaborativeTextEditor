import java.util.ArrayList;
import java.util.List;

public class BlockNode {
    int UID; //user id only 1-4
    long timestamp;
    String ID; //userId + timestamp
    String PID;
    boolean deleted = false;
    CharCRDT content;
    //List<BlockNode> children = new ArrayList<BlockNode>(); ->not needed, list in block CRDT

    public BlockNode(int uId, String parentId){
        UID = uId;
        timestamp = System.currentTimeMillis();
        ID = UID + ":" + timestamp;
        PID = parentId;
        content = new CharCRDT();
    }

    public BlockNode() { // root
        UID = -1;
        timestamp = -1;
        ID = "-1";
        PID = null;
        content = new CharCRDT();
    }
}
