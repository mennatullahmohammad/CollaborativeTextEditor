package com.editor.crdt;
import com.fasterxml.jackson.annotation.JsonProperty;
public class BlockNode {
    @JsonProperty("UID")
    int UID; //user id only 1-4
    @JsonProperty("ID")
    String ID; //userId + timestamp
    @JsonProperty("PID")
    String PID;
    @JsonProperty("deleted")
    boolean deleted = false;
    @JsonProperty("content")
    CharCRDT content;
    //static long counter = 0;
    //List<BlockNode> children = new ArrayList<BlockNode>(); ->not needed, list in block CRDT

    public BlockNode(int uId, String parentId){
        UID = uId;

        PID = parentId;
        content = new CharCRDT();
    }

    public BlockNode(int uId, String pId, String existingID) {
        this.UID = uId;
        if(existingID==null){
            ID = UID + ":" + System.currentTimeMillis();
        }
        else{
            this.ID = existingID;
        }
        this.PID = pId;
        this.content = new CharCRDT();
        this.deleted = false;
    }

    public BlockNode() { // root
        UID = -1;
        //counter = -1;
        ID = "-1";
        PID = null;
        content = new CharCRDT();
    }

    public String getID() { return ID; }
    public String getPID() { return PID; }
    public boolean isDeleted() { return deleted; }
    public CharCRDT getContent() { return content; }
}
