import java.util.HashMap;

public class BlockCRDT {
    BlockNode root;
    HashMap<String, BlockNode> map;
    public BlockCRDT(){
        root = new BlockNode();
        map = new HashMap<>();
        map.put(root.ID,root ); //root findable
    }
}
