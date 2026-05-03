package com.collaborativetexteditor.menna.backend;

public class OperationMessage{
    private String type; //operation type, "INSERT_CHAR", "DELETE_CHAR", "INSERT_BLOCK", "DELETE_BLOCK", "JOIN". "LEAVE", "CURSOR_UPDATE"
    private String sessionCode;
    private int userID;
    private String charID;
    private String blockID;
    private String parentID;
    private String parentBlockId;
    private long blockCounter;
    private int charCounter;
    private char letter;
    private boolean bold;
    private boolean italic;
    private String cursorBlockId;  // for cursor tracking
    private String cursorCharId;   //for cursor tracking
    private String username;
    private String cursorColor;
    private String crdtState;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getSessionCode() {
        return sessionCode;
    }

    public void setSessionCode(String sessionCode) {
        this.sessionCode = sessionCode;
    }

    public int getUserID() {
        return userID;
    }

    public void setUserID(int userID) {
        this.userID = userID;
    }

    public String getCharID() {
        return charID;
    }

    public void setCharID(String charID) {
        this.charID = charID;
    }

    public String getBlockID() {
        return blockID;
    }

    public void setBlockID(String blockID) {
        this.blockID = blockID;
    }

    public String getParentID() {
        return parentID;
    }

    public void setParentID(String parentID) {
        this.parentID = parentID;
    }

    public String getParentBlockId() {
        return parentBlockId;
    }

    public void setParentBlockId(String parentBlockId) {
        this.parentBlockId = parentBlockId;
    }

    public long getBlockCounter() {
        return blockCounter;
    }

    public void setBlockCounter(long blockCounter) {
        this.blockCounter = blockCounter;
    }

    public int getCharCounter() {
        return charCounter;
    }

    public void setCharCounter(int charCounter) {
        this.charCounter = charCounter;
    }

    public char getLetter() {
        return letter;
    }

    public void setLetter(char letter) {
        this.letter = letter;
    }

    public boolean isBold() {
        return bold;
    }

    public void setBold(boolean bold) {
        this.bold = bold;
    }

    public boolean isItalic() {
        return italic;
    }

    public void setItalic(boolean italic) {
        this.italic = italic;
    }

    public String getCursorBlockId() {
        return cursorBlockId;
    }

    public void setCursorBlockId(String cursorBlockId) {
        this.cursorBlockId = cursorBlockId;
    }

    public String getCursorCharId() {
        return cursorCharId;
    }

    public void setCursorCharId(String cursorCharId) {
        this.cursorCharId = cursorCharId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCursorColor() {
        return cursorColor;
    }

    public void setCursorColor(String cursorColor) {
        this.cursorColor = cursorColor;
    }

    public String getCrdtState() {
        return crdtState;
    }

    public void setCrdtState(String crdtState) {
        this.crdtState = crdtState;
    }
}