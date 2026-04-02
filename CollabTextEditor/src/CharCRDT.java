import java.util.HashMap;

public class CharCRDT {
    CharNode root;
    HashMap<String, CharNode> map;

    private void treeTraversal(CharNode currentNode, StringBuilder sb) {
        for(CharNode child : currentNode.children) {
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
    }

    public void Insert(int uId, String pId, char letter) {
        if (map.get(pId)==null){
            System.err.println("Error! couldn't locate parent");
            return;
        }
        CharNode newNode = new CharNode(uId, pId, letter);
        map.put(newNode.id, newNode);
        CharNode parent = map.get(pId);
        parent.children.add(newNode); //add node to parent's children list
        parent.children.sort((a, b) -> {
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

    public String buildText(){
        StringBuilder sb=new StringBuilder();
        treeTraversal(root, sb);
        return sb.toString();
    }
}


