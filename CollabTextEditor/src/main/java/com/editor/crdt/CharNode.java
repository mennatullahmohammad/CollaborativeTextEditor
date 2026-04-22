package com.editor.crdt;

public class CharNode {
    int uId; //user id only 1-4
    long timestamp;
    String id; //userId + timestamp
    String pId;
    char letter;
    boolean deleted = false;
    boolean bold = false;
    boolean italic = false;
    static long counter = 0;
    //List<CharNode> children = new ArrayList<CharNode>();

    public String getId() { return id; }
    public String getpId() { return pId; }
    public char getLetter() { return letter; }
    public boolean isDeleted() { return deleted; }
    public boolean isBold() { return bold; }
    public boolean isItalic() { return italic; }

    public void setDeleted(boolean deleted) { this.deleted = deleted; }
    public void setBold(boolean bold) { this.bold = bold; }
    public void setItalic(boolean italic) { this.italic = italic; }
    public CharNode(){ //default constructor for root
        uId = -1;
        timestamp = -1;
        id = "-1";
        pId = null;
        letter = '\0';
    }
    public CharNode(int uId, String parentId, char l, String existingID) {//for sent Nodes with existing IDs
        this.uId = uId;
        if(existingID==null){ //generates id
            id = uId + ":" + counter++;
        }else{
            id = existingID; //already exist
        }
        pId = parentId;
        letter = l;
    }
}
