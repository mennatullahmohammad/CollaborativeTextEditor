package com.editor.crdt;
import com.editor.model.OperationMessage;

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

}
