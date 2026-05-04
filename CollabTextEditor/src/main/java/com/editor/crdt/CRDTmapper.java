package com.editor.crdt;
import com.editor.model.OperationMessage;
import java.util.List;

public class CRDTmapper {
    private BlockCRDT blockCRDT;

    public CRDTmapper(BlockCRDT blockCRDT) {
        this.blockCRDT = blockCRDT;
    }
    public void operation(OperationMessage msg) {
        switch (msg.getType()) {
            case "INSERT_CHAR": {
                BlockNode block = blockCRDT.getBlock(msg.getBlockID());
                if (block == null) return; //the character's block isn't there yet
                block.content.Insert(msg.getUserID(), msg.getParentID(), msg.getLetter(), msg.getCharID());
                break;
            }

            case "DELETE_CHAR": {
                BlockNode block = blockCRDT.getBlock(msg.getBlockID());
                if (block == null) return;//the character's block isn't there yet
                block.content.setDelete(msg.getCharID(), true);
                break;
            }
            //for undo/ redo
            case "UNDELETE_CHAR": {
                BlockNode block = blockCRDT.getBlock(msg.getBlockID());
                if (block == null) return;
                block.content.setDelete(msg.getCharID(), false); //delete flag= false
                break;
            }

            case "FORMAT_CHAR": {
                BlockNode block = blockCRDT.getBlock(msg.getBlockID());
                if (block == null) return; //the character's block isn't there yet
                block.content.setBold(msg.getCharID(), msg.isBold());
                block.content.setItalic(msg.getCharID(), msg.isItalic());
                break;
            }

            case "INSERT_BLOCK": {
                blockCRDT.Insert(msg.getUserID(), msg.getParentBlockId(), msg.getBlockID());
                break;
            }

            case "DELETE_BLOCK": {
                blockCRDT.Delete(msg.getBlockID());
                break;
            }
            default: break;
        }
    }

    public NodeInfo getNodeAt(int cursorPos) {
        List<BlockNode> blocks = blockCRDT.getVisibleBlocks();
        int currentPos = 0;

        for (BlockNode block : blocks) {
            List<CharNode> nodes = block.getContent().getVisibleNodes();
            if (cursorPos >= currentPos && cursorPos <= currentPos + nodes.size()) {
                return new NodeInfo(block, nodes, cursorPos - currentPos);
            }
            currentPos += nodes.size() + 1; //for the newline between blocks
        }
        return null;
    }

    public static class NodeInfo {
        public final BlockNode block;
        public final List<CharNode> nodes;
        public final int posInBlock;

        public NodeInfo(BlockNode block, List<CharNode> nodes, int posInBlock) {
            this.block = block;
            this.nodes = nodes;
            this.posInBlock = posInBlock;
        }
    }
}
