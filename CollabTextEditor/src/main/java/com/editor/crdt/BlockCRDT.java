package com.editor.crdt;

import java.util.HashMap;
import java.util.List;
import java.util.ArrayList;

public class BlockCRDT {
    BlockNode root;
    HashMap<String, BlockNode> map;
    HashMap<String, List<BlockNode>> mapChildren;

    public BlockCRDT(){
        root = new BlockNode();
        map = new HashMap<>();
        map.put(root.ID,root ); //root findable
        mapChildren = new HashMap<>();
    }

    public void Insert(int uId, String pId, String id) {
        if (map.get(pId) == null) {
            System.err.println("Error! couldn't locate parent");
            return;
        }
        BlockNode newNode;
        newNode = new BlockNode(uId, pId, id);
        if (map.containsKey(newNode.ID)) return;

        map.put(newNode.ID, newNode);

        List<BlockNode> children = mapChildren.computeIfAbsent(pId, k -> new ArrayList<>());
        children.add(newNode);

        // Sort AFTER insert
        sortChildren(children);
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
    public BlockNode getBlock(String Id){//get block by id
        return map.get(Id);
    }

    public List<BlockNode> getOrderedBlocks() {
        List<BlockNode> result = new ArrayList<>();
        traverse(root, result);
        return result;
    }

    private void traverse(BlockNode node, List<BlockNode> result) {
        List<BlockNode> children = mapChildren.getOrDefault(node.ID, new ArrayList<>());
        for (BlockNode child : children) {
            if (!child.deleted)
                result.add(child);
            traverse(child, result); //recursion to search every child
        }
    }

    public String getRootID() {
        return root.ID;
    }

    public String getText() {
        StringBuilder result = new StringBuilder();
        List<BlockNode> blocks = getOrderedBlocks();

        for (int i = 0; i < blocks.size(); i++){
            if (!blocks.get(i).deleted){
                result.append(blocks.get(i).content.buildText());
                result.append("\n");
            }
        }
        return result.toString();
    }


    //return not deleted blocks to apply maybe italic/bold
    public List<BlockNode> getVisibleBlocks() {
        List<BlockNode> ordered = getOrderedBlocks();
        List<BlockNode> visible = new ArrayList<>();
        for (BlockNode b : ordered) {
            if (!b.deleted) visible.add(b);
        }
        return visible;
    }

    public String buildText() {
        StringBuilder sb = new StringBuilder();
        List<BlockNode> visible = getVisibleBlocks();
        for (int i = 0; i < visible.size(); i++) {
            sb.append(visible.get(i).content.buildText());
            if (i < visible.size() - 1) {
                sb.append("\n");
            }
        }
        return sb.toString();
    }

    public void splitBlock(String blockID, String charID){
        BlockNode originalBlock = map.get(blockID);
        if(originalBlock == null)
            return;

        BlockNode newBlock = new BlockNode(originalBlock.UID, originalBlock.PID, null);
        map.put(newBlock.ID, newBlock);

        List<BlockNode> siblings = mapChildren.computeIfAbsent(originalBlock.PID, k -> new ArrayList<>());
        siblings.add(newBlock);
        sortChildren(siblings);

        CharCRDT old = originalBlock.content;
        CharCRDT newc = newBlock.content;
        boolean move = false;

        for (CharNode node : originalBlock.content.map.values()) {
            if (node.id.equals(charID)) {
                move = true;
                continue;
            }

            if (move && !node.deleted) {
                newBlock.content.Insert(node.uId, node.pId, node.letter, null);
                node.deleted = true;
            }
        }
    }

    public void moveBlock(String blockID, String newPID){
        BlockNode block = map.get(blockID);
        if (block == null) {
            System.out.println("Block not found");
            return;
        }

        List<BlockNode> old = mapChildren.get(block.PID);
        if(old != null)
            old.remove(block);

        if (!map.containsKey(newPID)) {
            System.out.println("New parent not found");
            return;
        }

        block.PID = newPID;

        List<BlockNode> newList = mapChildren.get(newPID);
        if (newList == null) {
            newList = new ArrayList<BlockNode>();
            mapChildren.put(newPID, newList);
        }
        newList.add(block);
        sortChildren(newList);
    }

    public void copyBlock(String srcID, String newPID){
        BlockNode source = map.get(srcID);
        if (source == null) {
            System.out.println("Source block not found");
            return;
        }

        BlockNode newBlock = new BlockNode(source.UID, newPID);
        map.put(newBlock.ID, newBlock);

        List<BlockNode> children = mapChildren.computeIfAbsent(newPID, k -> new ArrayList<>());
        children.add(newBlock);
        sortChildren(children);

        for (CharNode node : source.content.map.values()) {
            if (!node.deleted) {
                newBlock.content.Insert(node.uId, node.pId, node.letter, null);
            }
        }
    }

    public void pasteContent(String fromID, String toID) {
        BlockNode from = map.get(fromID);
        BlockNode to = map.get(toID);

        if (from == null || to == null) return;

        for (CharNode node : from.content.map.values()) {
            if (!node.deleted) {
                to.content.Insert(node.uId, node.pId, node.letter, null);
            }
        }
    }

    private void sortChildren(List<BlockNode> children) {
        children.sort((a, b) -> {
            if (a.ID == null) return 1;
            if (b.ID == null) return -1;
            String[] aParts = a.ID.split(":");
            String[] bParts = b.ID.split(":");

            long aCounter = Long.parseLong(aParts[1]);
            long bCounter = Long.parseLong(bParts[1]);

            if (aCounter != bCounter)
                return Long.compare(bCounter, aCounter); // bigger first

            int aUID = Integer.parseInt(aParts[0]);
            int bUID = Integer.parseInt(bParts[0]);

            return Integer.compare(aUID, bUID);
        });
    }
}