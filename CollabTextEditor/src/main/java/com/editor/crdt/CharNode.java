package com.editor.crdt;
import com.fasterxml.jackson.annotation.JsonProperty;
public class CharNode {
    @JsonProperty("uID")
    int uId; //user id only 1-4
    @JsonProperty("timestamp")
    long timestamp;
    @JsonProperty("id")
    String id; //userId + timestamp
    @JsonProperty("pId")
    String pId;
    @JsonProperty("letter")
    char letter;
    @JsonProperty("deleted")
    boolean deleted = false;
    @JsonProperty("bold")
    boolean bold = false;
    @JsonProperty("italic")
    boolean italic = false;
    //static long counter = 0;
    //List<CharNode> children = new ArrayList<CharNode>();

    public int getUId() { return uId; }
    public String getId() { return id; }
    public String getpId() { return pId; }
    public long getTimestamp() { return timestamp; }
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
            //id = uId + ":" + counter++;
            id = uId + ":" + System.currentTimeMillis();;
        }else{
            id = existingID; //already exist
        }
        pId = parentId;
        letter = l;
    }
}
