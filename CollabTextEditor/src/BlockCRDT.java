import java.util.HashMap;

public class BlockCRDT {
    BlockNode root;
    HashMap<String, BlockNode> map;
    public BlockCRDT(){
        root = new BlockNode();
        map = new HashMap<>();
        map.put(root.ID,root ); //root findable
    }

    public void Insert(int uId, String pId) {
        if (map.get(pId)==null){
            System.err.println("Error! couldn't locate parent");
            return;
        }
        BlockNode newNode = new BlockNode(uId,pId);
        map.put(newNode.ID, newNode);
        BlockNode parent = map.get(pId);
        parent.children.add(newNode);
        parent.children.sort((a, b) -> {
            if (b.timestamp != a.timestamp)
                return Long.compare(b.timestamp, a.timestamp); //higher time first
            return Long.compare(a.UID, b.UID); //lower user id is first
        });
    }

    public void Delete(String Id){
        BlockNode block = map.get(Id);
        if(block==null) {
            System.err.println("Error! couldn't locate block");
            return;
        }
        block.deleted = true;

    }
}
