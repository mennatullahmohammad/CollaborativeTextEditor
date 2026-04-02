import java.util.ArrayList;
import java.util.List;

public class BlockNode {
    int UID; //user id only 1-4
    long timestamp;
    String ID; //userId + timestamp
    String PID;
    boolean deleted = false;
    CharCRDT content;
    static long counter = 0;
    //List<BlockNode> children = new ArrayList<BlockNode>(); ->not needed, list in block CRDT

    public BlockNode(int uId, String parentId){
        UID = uId;
        timestamp = counter++;
        ID = UID + ":" + timestamp;
        PID = parentId;
        content = new CharCRDT();
    }

    public BlockNode(int uId, String pId, long timestamp) {
        this.UID = uId;
        this.timestamp = timestamp;
        this.ID = uId + ":" + timestamp;
        this.PID = pId;
        this.content = new CharCRDT();
        this.deleted = false;
    }

    public BlockNode() { // root
        UID = -1;
        timestamp = -1;
        ID = "-1";
        PID = null;
        content = new CharCRDT();
    }
}
