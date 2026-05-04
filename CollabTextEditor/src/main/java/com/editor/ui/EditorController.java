package com.editor.ui;
import com.editor.crdt.BlockCRDT;
import com.editor.crdt.BlockNode;
import com.editor.crdt.CRDTmapper;
import com.editor.crdt.CharNode;
import com.editor.model.OperationMessage;                                                                       
import com.editor.model.SessionState;                                                                           
import com.editor.model.UndoManager;                                                                            
import com.editor.network.EditorWebSocketClient;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.FileChooser;
import javafx.scene.web.WebView; 

import java.io.File;                                                                                            
import java.io.IOException;                                                                                     
import java.net.URI;                                                                                            
import java.nio.file.Files;                                                                                     
import java.util.LinkedHashMap;                                                                                 
import java.util.List;
import java.util.Map; 


public class EditorController {
    @FXML private WebView previewPane;
    @FXML private TextArea textArea;
    @FXML private Label statusLabel;
    @FXML private Button boldBtn;
    @FXML private Button italicBtn;
    @FXML private Button undoBtn;
    @FXML private Button redoBtn;
    @FXML private ListView<String> usersList;
    private boolean boldActive = false;
    private boolean italicActive = false;
    private String fileName="file"; //TODO: put real name from back instead of placeholder
    private String  fileID= "1" ;//TODO: real file id integrate
    private boolean isViewer = false; //TODO: Rana shofe lw di m7taga ttshabk bl back kda wala wd3aha eh fl dnya
    private UndoManager undoManager = new UndoManager();
    private BlockCRDT blockCRDT = new BlockCRDT();
    private CRDTmapper mapper = new CRDTmapper(blockCRDT);
    private int userId = 1; // TODO: Put real user id

    // TODO: private EditorWebSocketClient client;
    @FXML private ListView<String> userListView;

    @FXML
    public void initialize() {
        // Create first block
        blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
        // TODO: Initialize WebSocket client if SessionState.sessionCode is not null
        // TODO: Define onMessage handler to process incoming OperationMessages (insert, delete, split, format)

        // Listen for typed characters
        textArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            KeyCode code = event.getCode();

            // Listen for backspace
            if (code == KeyCode.BACK_SPACE) {
                int cursorPos = textArea.getCaretPosition();
                if (cursorPos > 0) {
                    handleDelete(cursorPos);
                    refreshView(cursorPos - 1);
                    // TODO: send delete op over WebSocket
                }
                event.consume();

            } else if (code == KeyCode.ENTER) {
                int cursorPos = textArea.getCaretPosition();
                handleEnter(cursorPos);
                refreshView(cursorPos + 1);
                // TODO: send split op over WebSocket
                event.consume();

            } else if (code == KeyCode.SPACE) {
                int cursorPos = textArea.getCaretPosition();
                handleInsert(' ', cursorPos);
                refreshView(cursorPos + 1);
                // TODO: send insert op over WebSocket
                event.consume();
            }
        });


        textArea.addEventFilter(KeyEvent.KEY_TYPED, event -> {
            String ch = event.getCharacter();
            if (ch == null || ch.isEmpty()) return;
            char c = ch.charAt(0);

            // Skip control chars
            if (c < 32 || c == 127) return;

            int cursorPos = textArea.getCaretPosition();
            handleInsert(c, cursorPos);
            refreshView(cursorPos + 1);
            // TODO: send insert op over WebSocket
            event.consume();
        });
        textArea.caretPositionProperty().addListener((obs, oldVal, newVal) -> {
            int pos = newVal.intValue();
            CRDTmapper.NodeInfo info = mapper.getNodeAt(pos);
            if (info != null && info.posInBlock > 0) {
                CharNode node = info.nodes.get(info.posInBlock - 1);
                boldBtn.setStyle(node.isBold()
                        ? "-fx-background-color: #90CAF9; -fx-font-weight: bold;" : "");
                italicBtn.setStyle(node.isItalic()
                        ? "-fx-background-color: #90CAF9; -fx-font-style: italic;" : "");
            } else {
                boldBtn.setStyle("");
                italicBtn.setStyle("");
            }
        });
    }
    
    private void handleInsert(char c, int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info == null) return;

        String parentId = info.posInBlock == 0
                ? info.block.getContent().getRootID()
                : info.nodes.get(info.posInBlock - 1).getId();

        String newNodeId= info.block.getContent().Insert(userId, parentId, c, null);
        if (newNodeId == null) return;

        // redo first-> insert char
        OperationMessage redo = new OperationMessage();
        redo.setType("UNDELETE_CHAR");
        redo.setUserID(userId);
        redo.setBlockID(info.block.getID());
        redo.setCharID(newNodeId);
        redo.setParentID(parentId);
        redo.setLetter(c);

        // undo+ delete it from undo
        OperationMessage undo = new OperationMessage();
        undo.setType("DELETE_CHAR");
        undo.setUserID(userId);
        undo.setBlockID(info.block.getID());
        undo.setCharID(newNodeId);

        undoManager.record(undo, redo);

        // TODO: client.sendOp(redo); (Send insert operation to backend)
    }

    private void handleDelete(int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info != null && info.posInBlock > 0) {
            CharNode toDelete = info.nodes.get(info.posInBlock - 1);
            String nodeId = toDelete.getId();
            String parentId = toDelete.getpId();
            char letter = toDelete.getLetter();

            info.block.getContent().setDelete(nodeId, true);

            // undo ->delete
            OperationMessage undo = new OperationMessage();
            undo.setType("UNDELETE_CHAR");
            undo.setUserID(userId);
            undo.setBlockID(info.block.getID());
            undo.setCharID(nodeId);
            undo.setParentID(parentId);
            undo.setLetter(letter);

            // redo
            OperationMessage redo = new OperationMessage();
            redo.setType("DELETE_CHAR");
            redo.setUserID(userId);
            redo.setBlockID(info.block.getID());
            redo.setCharID(nodeId);

            undoManager.record(undo, redo);

            // TODO: client.sendOp(redo); (Send delete operation to backend)
        }
    }

    private void handleEnter(int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info == null) return;

        String splitCharId = info.posInBlock == 0
                ? info.block.getContent().getRootID()
                : info.nodes.get(info.posInBlock - 1).getId();

        blockCRDT.splitBlock(info.block.getID(), splitCharId);

        // TODO: Send split operation to backend
        // OperationMessage split = new OperationMessage();
        // split.setType("SPLIT_BLOCK");
        // ...
        // client.sendOp(split);
    }


    private void updatePreview() {
        List<BlockNode> blocks = blockCRDT.getVisibleBlocks();
        StringBuilder html = new StringBuilder();
        html.append("""
                <html>
                <body style='
                    font-family: Raleway, sans-serif;
                    font-size: 16px;
                    padding: 12px;
                    margin: 0;
                    font-weight: 400;
                    background: white;
                    line-height: 1.6;
                '>
                """);

        for (BlockNode block : blocks) {
            html.append("<p style='margin:0; padding: 2px 0;'>");
            List<CharNode> nodes = block.getContent().getVisibleNodes();
            if (nodes.isEmpty()) {
                html.append("&nbsp;");
            } else {
                for (CharNode node : nodes) {
                    String open = "", close = "";
                    if (node.isBold())   { open += "<b>";  close = "</b>"  + close; }
                    if (node.isItalic()) { open += "<i>";  close = "</i>"  + close; }
                    char c = node.getLetter();
                    // esc HTML special chars
                    String escaped = switch (c) {
                        case '&'  -> "&amp;";
                        case '<'  -> "&lt;";
                        case '>'  -> "&gt;";
                        case ' '  -> "&nbsp;";
                        default   -> String.valueOf(c);
                    };
                    html.append(open).append(escaped).append(close);
                }
            }
            html.append("</p>");
        }

        html.append("</body></html>");
        previewPane.getEngine().loadContent(html.toString());
    }

    private void refreshView(int newCaretPos) {
        List<BlockNode> blocks = blockCRDT.getVisibleBlocks();
        StringBuilder text = new StringBuilder();

        for (int i = 0; i < blocks.size(); i++) {
            List<CharNode> nodes = blocks.get(i).getContent().getVisibleNodes();
            for (CharNode node : nodes) {
                text.append(node.getLetter());
            }
            if (i < blocks.size() - 1) {
                text.append("\n");
            }
        }

        textArea.setText(text.toString());
        textArea.positionCaret(Math.min(newCaretPos, text.length()));
        updatePreview();
    }

    @FXML
    public void undo() {
        if (!undoManager.canUndo()) {
            statusLabel.setText("No changes to undo");
            return;
        }
        OperationMessage op = undoManager.undo();
        mapper.operation(op);
        refreshView(textArea.getCaretPosition());
        statusLabel.setText("Undo done");
    }

    @FXML
    public void redo() {
        if (!undoManager.canRedo()) {
            statusLabel.setText("No action to redo");
            return;
        }
        OperationMessage op = undoManager.redo();
        mapper.operation(op);
        refreshView(textArea.getCaretPosition());
        statusLabel.setText("Redo done");
    }

    @FXML
    public void onBold() {
        toggleStyle(true);
    }

    @FXML
    public void onItalic() {
        toggleStyle(false);
    }

    private void toggleStyle(boolean isBold) {
        IndexRange selection = textArea.getSelection();
        if (selection.getLength() == 0) {
            statusLabel.setText("Select text first");
            return;
        }
        //if all chars are styled
        boolean allStyled = true;
        for (int i = selection.getStart(); i < selection.getEnd(); i++) {
            CRDTmapper.NodeInfo info = mapper.getNodeAt(i + 1);
            if (info != null && info.posInBlock > 0) {
                CharNode node = info.nodes.get(info.posInBlock - 1);
                if (isBold && !node.isBold())   { allStyled = false; break; }
                if (!isBold && !node.isItalic()) { allStyled = false; break; }
            }
        }

        boolean applyStyle = !allStyled;
        for (int i = selection.getStart(); i < selection.getEnd(); i++) {
            CRDTmapper.NodeInfo info = mapper.getNodeAt(i + 1);
            if (info != null && info.posInBlock > 0) {
                CharNode node = info.nodes.get(info.posInBlock - 1);
                if (isBold) info.block.getContent().setBold(node.getId(), applyStyle);
                else        info.block.getContent().setItalic(node.getId(), applyStyle);
                // TODO: send format op over WebSocket
                // OperationMessage format = new OperationMessage();
                // format.setType(isBold ? "BOLD" : "ITALIC");
                // format.setCharID(node.getId());
                // ...
                // client.sendOp(format);
            }
        }

        statusLabel.setText((isBold ? "Bold" : "Italic") + " toggled");
        refreshView(textArea.getCaretPosition());
    }


    @FXML
    public void onImport() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        File file = fc.showOpenDialog(textArea.getScene().getWindow());
        if (file == null) return;
        try {
            String content = Files.readString(file.toPath());

            // Reset document
            blockCRDT = new BlockCRDT();
            mapper = new CRDTmapper(blockCRDT);

            String[] lines = content.split("\n", -1);
            for (String line : lines) {
                blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
                List<BlockNode> visible = blockCRDT.getVisibleBlocks();
                BlockNode newBlock = visible.get(visible.size() - 1);
                newBlock.getContent().appendText(userId, line);
            }

            refreshView(0);
            fileName = file.getName();
            statusLabel.setText("Imported: " + file.getName());
        } catch (IOException e) {
            statusLabel.setText("Import failed: " + e.getMessage());
        }
    }

    @FXML
    public void onExport() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        File file = fc.showSaveDialog(textArea.getScene().getWindow());
        if (file == null) return;
        try {
            StringBuilder content = new StringBuilder();
            List<BlockNode> blocks = blockCRDT.getVisibleBlocks();
            for (int i = 0; i < blocks.size(); i++) {
                content.append(blocks.get(i).getContent().buildText());
                if (i < blocks.size() - 1) content.append("\n");
            }
            Files.writeString(file.toPath(), content.toString());
            statusLabel.setText("Exported: " + file.getName());
        } catch (IOException e) {
            statusLabel.setText("Export failed: " + e.getMessage());
        }
    }

    @FXML
    public void newFile() {
        TextInputDialog dialog = new TextInputDialog("New");
        dialog.setTitle("New File");
        dialog.setHeaderText("Enter file name please <3 ");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(name -> {
            blockCRDT = new BlockCRDT();
            mapper    = new CRDTmapper(blockCRDT);
            blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
            fileName = name;
            refreshView(0);
            statusLabel.setText("New file added: " + name);
            // TODO Nada: send create-file request to server
        });
    }

    @FXML
    public void openFile() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Open File");
        dialog.setHeaderText("Enter file name to open <3");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(name -> {
            fileName = name;
            statusLabel.setText("Opening: " + name);
            // TODO Nada: load file from server by name or u can change it to id if u want, whatever is easier
        });
    }

    @FXML
    public void rename() {
        TextInputDialog dialog = new TextInputDialog(fileName);
        dialog.setTitle("Rename File");
        dialog.setHeaderText("Enter new name for file:");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(name -> {
            fileName = name;
            statusLabel.setText("New file name " + name+" :)");
            // TODO Nada: send rename request to server
        });
    }

    @FXML
    public void deleteFile() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + fileName + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setGraphic(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                blockCRDT = new BlockCRDT(); //all history reset
                mapper    = new CRDTmapper(blockCRDT);
                blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
                fileName = "New";
                refreshView(0);
                statusLabel.setText("File deleted :(");
                // TODO Nada: send delete request to server
            }
        });
    }

    @FXML
    public void showShareCodes() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Share Codes");
        alert.setHeaderText("Share these codes with collaborators:");
        alert.setContentText(
                "Editor code:  edit" + fileID + "\n\n" +
                        "Viewer code:  view" + fileID + "\n\n" +
                        "(Viewers can read but not edit files!!!)"
        );
        alert.setGraphic(null);
        alert.showAndWait();
        // TODO: replace with real codes from server
    }

    @FXML
    public void joinSession() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Join Session");
        dialog.setHeaderText("Enter share code :D");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(code -> {
            if (code.startsWith("view")) {
                isViewer = true;
                textArea.setEditable(false);
                boldBtn.setDisable(true);
                italicBtn.setDisable(true);
                statusLabel.setText("Joined as viewer!");
            } else if (code.startsWith("edit")) {
                isViewer = false;
                textArea.setEditable(true);
                boldBtn.setDisable(false);
                italicBtn.setDisable(false);
                statusLabel.setText("Joined as editor!");
            } else {
                statusLabel.setText("Invalid code.");
            }
            // TODO: send join request to server
        });
    }
}