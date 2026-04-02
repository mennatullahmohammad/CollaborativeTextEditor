import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class CharCRDT {
    CharNode root;
    HashMap<String, CharNode> map;
    HashMap<String,List<CharNode>> mapChildren; //key is parent id, value is list of children

    private void treeTraversal(CharNode currentNode, StringBuilder sb) { //preorder traversal
        List<CharNode> children = mapChildren.get(currentNode.id);
        if(children == null) return;
        for(CharNode child : children) {
            if (!child.deleted) {
                sb.append(child.letter);
            }
            treeTraversal(child, sb);
        }
    }

    public CharCRDT() {
        root = new CharNode();
        map = new HashMap<>();
        map.put(root.id, root); // so root is findable too
        mapChildren = new HashMap<>();
    }

    public void Insert(int uId, String pId, char letter) {
        if (map.get(pId)==null){
            System.err.println("Error! couldn't locate parent");
            return;
        }
        CharNode newNode = new CharNode(uId, pId, letter);
        map.put(newNode.id, newNode);
        List<CharNode> children = mapChildren.computeIfAbsent(pId,k -> new ArrayList<>());
        children.add(newNode);
        children.sort((a, b) -> {
            if (b.timestamp != a.timestamp)
                return Long.compare(b.timestamp, a.timestamp); //higher timestamp is prioritized
            return Long.compare(a.uId, b.uId); //lower uId is prioritized
        });
    }
    public void setDelete(String nodeId, boolean value){
        CharNode CN = map.get(nodeId);
        if(CN==null){
            System.err.println("Error! couldn't locate node");
            return;
        }
        CN.deleted = value;
    }

    public void setBold(String nodeId, boolean value) {
        CharNode CN = map.get(nodeId);
        if(CN==null){
            System.err.println("Error! couldn't locate node");
            return;
        }
        CN.bold = value;
    }

    public void setItalic(String nodeId, boolean value) {
        CharNode CN = map.get(nodeId);
        if(CN==null){
            System.err.println("Error! couldn't locate node");
            return;
        }
        CN.italic = value;
    }

    public String buildText(){ //call to build the text from the CRDT
        StringBuilder sb=new StringBuilder();
        treeTraversal(root, sb);
        return sb.toString();
    }
}


