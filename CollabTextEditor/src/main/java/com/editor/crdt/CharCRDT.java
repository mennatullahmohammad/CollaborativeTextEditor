package com.editor.crdt;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
public class CharCRDT {
    CharNode root;
    HashMap<String, CharNode> map;
    HashMap<String,List<CharNode>> mapChildren; //key is parent id, value is list of children

    private void treeTraversal(CharNode currentNode, StringBuilder sb) { //preorder traversal
        List<CharNode> children = mapChildren.get(currentNode.id);
        if(children == null || children.isEmpty()) return;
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

    public String getRootID() {
        return root.id;
    }


    public String Insert(int uId, String pId, char letter, String id) {
        if (map.get(pId) == null) {
            System.err.println("Error! couldn't locate parent");
            return null;
        }

        CharNode newNode;
        newNode = new CharNode(uId, pId, letter, id);
        if (map.containsKey(newNode.id)) return null; //already exists
        map.put(newNode.id, newNode);
        List<CharNode> children = mapChildren.computeIfAbsent(pId, k -> new ArrayList<>());
        children.add(newNode);
        sortChildren(children);
        return newNode.id;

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

    public List<CharNode> getOrderedChars() {
        List<CharNode> result = new ArrayList<>();
        collectOrdered(root, result);
        return result;
    }

    //get all non deleted nodes to apply bold/italic
    public List<CharNode> getVisibleNodes() {
        List<CharNode> allNodes = getOrderedChars();
        List<CharNode> visible = new ArrayList<>();
        for (CharNode node : allNodes) {
            if (!node.isDeleted()) {
                visible.add(node);
            }
        }
        return visible;
    }

    private void collectOrdered(CharNode node, List<CharNode> result) {
        List<CharNode> children = mapChildren.get(node.id);
        if (children == null) return;
        for (CharNode child : children) {
            result.add(child);
            collectOrdered(child, result);
        }
    }

    public void appendText(int uId, String text) {
        String lastId = root.id;
        List<CharNode> ordered = getOrderedChars();
        for (CharNode n : ordered) {
            if (!n.deleted) lastId = n.id;
        }
        for (char c : text.toCharArray()) {
            Insert(uId, lastId, c,null);
            List<CharNode> children = mapChildren.get(lastId);
            if (children != null && !children.isEmpty()) {
                lastId = children.get(children.size() - 1).id;
            }
        }
    }

    private void sortChildren(List<CharNode> children) {
        children.sort((a, b) -> {
            String[] aParts = a.id.split(":");
            String[] bParts = b.id.split(":");

            long aCounter = Long.parseLong(aParts[1]);
            long bCounter = Long.parseLong(bParts[1]);

            if (aCounter != bCounter)
                return Long.compare(bCounter, aCounter);

            int aUID = Integer.parseInt(aParts[0]);
            int bUID = Integer.parseInt(bParts[0]);

            return Integer.compare(aUID, bUID);
        });
    }
}


