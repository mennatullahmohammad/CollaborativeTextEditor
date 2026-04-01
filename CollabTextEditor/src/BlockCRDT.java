import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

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

    //get block by id
    public BlockNode getBlock(String Id){
        BlockNode block = map.get(Id); //get block by id
        return block;
    }

    public List<BlockNode> getOrderedBlocks() {
        List<BlockNode> result = new ArrayList<>();
        traverse(root, result);
        return result;
    }

    private void traverse(BlockNode node, List<BlockNode> result) {
        for (BlockNode child : node.children) {
            if (!child.deleted)
                result.add(child);
            traverse(child, result); //recursion to search every child
        }
    }

    // todo:needs get text in character crdt
    public void getText() {
        return;
    }
}
