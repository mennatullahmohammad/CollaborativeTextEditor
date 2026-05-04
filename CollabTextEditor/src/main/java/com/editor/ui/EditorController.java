package com.editor.ui;

import com.editor.crdt.BlockCRDT;
import com.editor.crdt.BlockNode;
import com.editor.crdt.CRDTmapper;
import com.editor.crdt.CharNode;
import com.editor.model.OperationMessage;
import com.editor.model.SessionState;
import com.editor.model.UndoManager;
import com.editor.network.EditorWebSocketClient;
import com.editor.service.FileHandler;
import com.editor.service.SessionDocument;
import com.editor.service.SessionResponse;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.web.WebView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.util.ArrayList;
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
    @FXML private Label sessionInfoLabel;

    private String fileName = "file";
    private String fileID = null;

    private BlockCRDT blockCRDT = new BlockCRDT();
    private CRDTmapper mapper   = new CRDTmapper(blockCRDT);
    private int userId = 1;

    private EditorWebSocketClient wsClient;
    private final UndoManager undoManager = new UndoManager();
    private final Map<Integer, String> activeUsers = new LinkedHashMap<>();
    private final Map<Integer, String> userCursors = new LinkedHashMap<>();

    @FXML
    public void initialize() {
        blockCRDT.Insert(0, blockCRDT.getRootID(), "0:0");

        if (sessionInfoLabel != null && SessionState.sessionCode != null) {
            sessionInfoLabel.setText("Session: " + SessionState.sessionCode +
                    (SessionState.isEditor ? "  [editor]" : "  [viewer]"));
        }

        if (!SessionState.isEditor) {
            textArea.setEditable(false);
            boldBtn.setDisable(true);
            italicBtn.setDisable(true);
            if (undoBtn != null) undoBtn.setDisable(true);
            if (redoBtn != null) redoBtn.setDisable(true);
            statusLabel.setText("Viewer mode — read only");
        }

        if (SessionState.sessionCode != null && !SessionState.sessionCode.isEmpty()) {
            connectWebSocket();
        }

        usersList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if      (item.contains("(red)"))    setStyle("-fx-text-fill: #e53935; -fx-font-weight: bold;");
                    else if (item.contains("(blue)"))   setStyle("-fx-text-fill: #1e88e5; -fx-font-weight: bold;");
                    else if (item.contains("(green)"))  setStyle("-fx-text-fill: #43a047; -fx-font-weight: bold;");
                    else if (item.contains("(purple)")) setStyle("-fx-text-fill: #8e24aa; -fx-font-weight: bold;");
                    else                                setStyle("-fx-text-fill: #888888;");
                }
            }
        });

        textArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            KeyCode code = event.getCode();
            if (event.isControlDown() && code == KeyCode.Z) { onUndo(); event.consume(); return; }
            if (event.isControlDown() && code == KeyCode.Y) { onRedo(); event.consume(); return; }
            if (!SessionState.isEditor) {
                if (code == KeyCode.BACK_SPACE || code == KeyCode.ENTER || code == KeyCode.SPACE)
                    event.consume();
                return;
            }
            if (code == KeyCode.BACK_SPACE) {
                int pos = textArea.getCaretPosition();
                if (pos > 0) { handleDelete(pos); refreshView(pos - 1); }
                event.consume();
            } else if (code == KeyCode.ENTER) {
                int pos = textArea.getCaretPosition();
                handleEnter(pos); refreshView(pos + 1); event.consume();
            } else if (code == KeyCode.SPACE) {
                int pos = textArea.getCaretPosition();
                handleInsert(' ', pos); refreshView(pos + 1); event.consume();
            }
        });

        textArea.addEventFilter(KeyEvent.KEY_TYPED, event -> {
            if (!SessionState.isEditor) { event.consume(); return; }
            String ch = event.getCharacter();
            if (ch == null || ch.isEmpty()) return;
            char c = ch.charAt(0);
            if (c < 32 || c == 127) return;
            int pos = textArea.getCaretPosition();
            handleInsert(c, pos); refreshView(pos + 1); event.consume();
        });

        textArea.caretPositionProperty().addListener((obs, oldVal, newVal) -> {
            int pos = newVal.intValue();
            CRDTmapper.NodeInfo info = mapper.getNodeAt(pos);
            if (info != null && info.posInBlock > 0) {
                CharNode node = info.nodes.get(info.posInBlock - 1);
                boldBtn.setStyle(node.isBold() ? "-fx-background-color: #90CAF9; -fx-font-weight: bold;" : "");
                italicBtn.setStyle(node.isItalic() ? "-fx-background-color: #90CAF9; -fx-font-style: italic;" : "");
            } else {
                boldBtn.setStyle(""); italicBtn.setStyle("");
            }
            if (SessionState.isEditor) sendCursorUpdate(pos);
        });
    }

    private void connectWebSocket() {
        try {
            URI uri = new URI("ws://localhost:8080/ws-raw");
            wsClient = new EditorWebSocketClient(uri, this::handleIncomingMessage);
            wsClient.connect();
            statusLabel.setText("Connecting...");
        } catch (Exception e) {
            statusLabel.setText("Cannot connect to server — is it running?");
        }
    }

    private void handleIncomingMessage(OperationMessage op) {
        switch (op.getType()) {
            case "JOIN_ACK" -> {
                userId = op.getUserID();
                SessionState.userId      = op.getUserID();
                SessionState.username    = op.getUsername();
                SessionState.cursorColor = op.getCursorColor();
                activeUsers.put(op.getUserID(), op.getUsername() + " (" + op.getCursorColor() + ") [you]");
                refreshUsersList();
                statusLabel.setText("Connected as " + op.getUsername() + " (" + op.getCursorColor() + ")");
            }
            case "USER_JOINED" -> {
                activeUsers.put(op.getUserID(), op.getUsername() + " (" + op.getCursorColor() + ")");
                refreshUsersList();
                statusLabel.setText(op.getUsername() + " joined");
            }
            case "USER_LEFT" -> {
                activeUsers.remove(op.getUserID());
                refreshUsersList();
                statusLabel.setText("User " + op.getUserID() + " left");
            }
            case "CURSOR_UPDATE" -> {
                activeUsers.computeIfPresent(op.getUserID(), (id, name) ->
                        name.replaceAll(" \\[at .*]$", "") + " [at block " + op.getCursorBlockId() + "]");
                userCursors.put(op.getUserID(), op.getCursorCharId());
                refreshUsersList();
                updatePreview();
            }
            case "ERROR"        -> statusLabel.setText("Error: " + op.getUsername());
            case "DISCONNECTED" -> statusLabel.setText("Disconnected: " + op.getUsername());
            default -> {
                int saved = textArea.getCaretPosition();
                mapper.operation(op);
                refreshView(saved);
            }
        }
    }

    private void sendOp(OperationMessage op) {
        if (wsClient != null && wsClient.isOpen()) wsClient.sendOp(op);
    }

    private void sendCursorUpdate(int caretPos) {
        if (wsClient == null || !wsClient.isOpen()) return;
        CRDTmapper.NodeInfo info = mapper.getNodeAt(caretPos);
        if (info == null) return;
        String cursorCharId = info.posInBlock == 0
                ? info.block.getContent().getRootID()
                : info.nodes.get(info.posInBlock - 1).getId();
        OperationMessage cursor = new OperationMessage();
        cursor.setType("CURSOR_UPDATE");
        cursor.setCursorBlockId(info.block.getID());
        cursor.setCursorCharId(cursorCharId);
        wsClient.sendOp(cursor);
    }

    private void handleInsert(char c, int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info == null) return;
        String parentId = info.posInBlock == 0
                ? info.block.getContent().getRootID()
                : info.nodes.get(info.posInBlock - 1).getId();
        String newNodeId = info.block.getContent().Insert(userId, parentId, c, null);
        if (newNodeId == null) return;

        OperationMessage insertOp = new OperationMessage();
        insertOp.setType("INSERT_CHAR"); insertOp.setUserID(userId);
        insertOp.setBlockID(info.block.getID()); insertOp.setCharID(newNodeId);
        insertOp.setParentID(parentId); insertOp.setLetter(c);
        sendOp(insertOp);

        OperationMessage undo = new OperationMessage();
        undo.setType("DELETE_CHAR"); undo.setUserID(userId);
        undo.setBlockID(info.block.getID()); undo.setCharID(newNodeId);

        OperationMessage redo = new OperationMessage();
        redo.setType("UNDELETE_CHAR"); redo.setUserID(userId);
        redo.setBlockID(info.block.getID()); redo.setCharID(newNodeId);

        undoManager.record(undo, redo);
        updateUndoButtons();
    }

    private void handleDelete(int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info == null || info.posInBlock <= 0) return;
        CharNode toDelete = info.nodes.get(info.posInBlock - 1);
        String nodeId   = toDelete.getId();
        String parentId = toDelete.getpId();
        char letter     = toDelete.getLetter();
        info.block.getContent().setDelete(nodeId, true);

        OperationMessage deleteOp = new OperationMessage();
        deleteOp.setType("DELETE_CHAR"); deleteOp.setUserID(userId);
        deleteOp.setBlockID(info.block.getID()); deleteOp.setCharID(nodeId);
        sendOp(deleteOp);

        OperationMessage undo = new OperationMessage();
        undo.setType("UNDELETE_CHAR"); undo.setUserID(userId);
        undo.setBlockID(info.block.getID()); undo.setCharID(nodeId);
        undo.setParentID(parentId); undo.setLetter(letter);

        OperationMessage redo = new OperationMessage();
        redo.setType("DELETE_CHAR"); redo.setUserID(userId);
        redo.setBlockID(info.block.getID()); redo.setCharID(nodeId);

        undoManager.record(undo, redo);
        updateUndoButtons();
    }

    private void handleEnter(int cursorPos) {
        CRDTmapper.NodeInfo info = mapper.getNodeAt(cursorPos);
        if (info == null) return;

        String newBlockId = userId + ":" + System.currentTimeMillis();
        blockCRDT.Insert(userId, info.block.getID(), newBlockId);

        OperationMessage blockOp = new OperationMessage();
        blockOp.setType("INSERT_BLOCK");
        blockOp.setUserID(userId);
        blockOp.setBlockID(newBlockId);
        blockOp.setParentBlockId(info.block.getID());
        sendOp(blockOp);

        List<CharNode> nodesToMove = info.nodes.subList(info.posInBlock, info.nodes.size());
        BlockNode newBlock = blockCRDT.getBlock(newBlockId);

        for (CharNode node : new ArrayList<>(nodesToMove)) {
            node.setDeleted(true);
            OperationMessage del = new OperationMessage();
            del.setType("DELETE_CHAR"); del.setUserID(userId);
            del.setBlockID(info.block.getID()); del.setCharID(node.getId());
            sendOp(del);

            newBlock.getContent().Insert(node.getUId(), node.getpId(), node.getLetter(), node.getId());
            OperationMessage ins = new OperationMessage();
            ins.setType("INSERT_CHAR"); ins.setUserID(node.getUId());
            ins.setBlockID(newBlockId); ins.setCharID(node.getId());
            ins.setParentID(node.getpId()); ins.setLetter(node.getLetter());
            sendOp(ins);
        }
    }

    @FXML
    public void onUndo() {
        if (!SessionState.isEditor || !undoManager.canUndo()) { statusLabel.setText("Nothing to undo"); return; }
        OperationMessage op = undoManager.undo();
        applyLocalOp(op);
        if (!op.getType().equals("UNDELETE_CHAR")) sendOp(op);
        refreshView(textArea.getCaretPosition());
        updateUndoButtons();
        statusLabel.setText("Undo done");
    }

    @FXML
    public void onRedo() {
        if (!SessionState.isEditor || !undoManager.canRedo()) { statusLabel.setText("Nothing to redo"); return; }
        OperationMessage op = undoManager.redo();
        applyLocalOp(op);
        if (!op.getType().equals("UNDELETE_CHAR")) sendOp(op);
        refreshView(textArea.getCaretPosition());
        updateUndoButtons();
        statusLabel.setText("Redo done");
    }

    private void applyLocalOp(OperationMessage op) {
        if ("UNDELETE_CHAR".equals(op.getType())) {
            BlockNode block = blockCRDT.getBlock(op.getBlockID());
            if (block != null) block.getContent().setDelete(op.getCharID(), false);
        } else {
            mapper.operation(op);
        }
    }

    // ─── Formatting ──────────────────────────────────────────────────────────

    @FXML public void onBold()   { toggleStyle(true);  }
    @FXML public void onItalic() { toggleStyle(false); }

    private void toggleStyle(boolean isBold) {
        IndexRange selection = textArea.getSelection();
        if (selection.getLength() == 0) { statusLabel.setText("Select text first"); return; }
        boolean allStyled = true;
        for (int i = selection.getStart(); i < selection.getEnd(); i++) {
            CRDTmapper.NodeInfo info = mapper.getNodeAt(i + 1);
            if (info != null && info.posInBlock > 0) {
                CharNode node = info.nodes.get(info.posInBlock - 1);
                if (isBold && !node.isBold())    { allStyled = false; break; }
                if (!isBold && !node.isItalic()) { allStyled = false; break; }
            }
        }
        boolean applyStyle = !allStyled;
        for (int i = selection.getStart(); i < selection.getEnd(); i++) {
            CRDTmapper.NodeInfo info = mapper.getNodeAt(i + 1);
            if (info == null || info.posInBlock <= 0) continue;
            CharNode node     = info.nodes.get(info.posInBlock - 1);
            boolean oldBold   = node.isBold();
            boolean oldItalic = node.isItalic();
            if (isBold) info.block.getContent().setBold(node.getId(), applyStyle);
            else        info.block.getContent().setItalic(node.getId(), applyStyle);
            OperationMessage fmt = new OperationMessage();
            fmt.setType("FORMAT_CHAR"); fmt.setCharID(node.getId());
            fmt.setBlockID(info.block.getID()); fmt.setBold(node.isBold()); fmt.setItalic(node.isItalic());
            sendOp(fmt);
            OperationMessage undo = new OperationMessage();
            undo.setType("FORMAT_CHAR"); undo.setCharID(node.getId());
            undo.setBlockID(info.block.getID()); undo.setBold(oldBold); undo.setItalic(oldItalic);
            OperationMessage redo = new OperationMessage();
            redo.setType("FORMAT_CHAR"); redo.setCharID(node.getId());
            redo.setBlockID(info.block.getID()); redo.setBold(node.isBold()); redo.setItalic(node.isItalic());
            undoManager.record(undo, redo);
        }
        statusLabel.setText((isBold ? "Bold" : "Italic") + " toggled");
        updateUndoButtons();
        refreshView(textArea.getCaretPosition());
    }

    // ─── File operations (merged from File 1 with real server calls) ──────────

    @FXML
    public void onImport() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        File file = fc.showOpenDialog(textArea.getScene().getWindow());
        if (file == null) return;
        try {
            String content = Files.readString(file.toPath());
            blockCRDT = new BlockCRDT();
            mapper = new CRDTmapper(blockCRDT);
            undoManager.clear();

            String[] lines = content.split("\n", -1);
            for (String line : lines) {
                blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
                List<BlockNode> visible = blockCRDT.getVisibleBlocks();
                visible.get(visible.size() - 1).getContent().appendText(userId, line);
            }

            // Sync imported content to server if a file is open
            if (fileID != null) {
                new Thread(() -> {
                    try {
                        FileHandler.saveFile(fileID, blockCRDT);
                    } catch (Exception e) {
                        javafx.application.Platform.runLater(() ->
                                statusLabel.setText("Import saved but server sync failed."));
                    }
                }).start();
            }

            refreshView(0);
            updateUndoButtons();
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
            new Thread(() -> {
                try {
                    String newId = FileHandler.createNewFile(name);
                    SessionResponse session = FileHandler.createNewSession();

                    javafx.application.Platform.runLater(() -> {
                        fileID = newId;
                        SessionState.editorCode = (session.codes != null && session.codes.length > 0)
                                ? session.codes[0] : null;
                        SessionState.viewerCode = (session.codes != null && session.codes.length > 1)
                                ? session.codes[1] : null;
                        blockCRDT = new BlockCRDT();
                        mapper    = new CRDTmapper(blockCRDT);
                        undoManager.clear();
                        blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
                        fileName = name;
                        refreshView(0);
                        updateUndoButtons();
                        statusLabel.setText("New file created: " + name);
                    });
                } catch (Exception e) {
                    javafx.application.Platform.runLater(() ->
                            statusLabel.setText("Failed to create file: " + e.getMessage()));
                }
            }).start();
        });
    }

    @FXML
    public void openFile() {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Open File");
        dialog.setHeaderText("Enter file id to open <3");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(id -> {
            new Thread(() -> {
                try {
                    BlockCRDT loaded = FileHandler.openFile(id);
                    javafx.application.Platform.runLater(() -> {
                        fileID = id;
                        blockCRDT = loaded;
                        mapper = new CRDTmapper(blockCRDT);
                        undoManager.clear();
                        SessionState.editorCode = null;
                        SessionState.viewerCode = null;
                        refreshView(0);
                        updateUndoButtons();
                        statusLabel.setText("Opened file: " + id);
                    });
                } catch (Exception e) {
                    javafx.application.Platform.runLater(() ->
                            statusLabel.setText("Failed to open file: " + e.getMessage()));
                }
            }).start();
        });
    }

    @FXML
    public void rename() {
        TextInputDialog dialog = new TextInputDialog(fileName);
        dialog.setTitle("Rename File");
        dialog.setHeaderText("Enter new name for file:");
        dialog.setGraphic(null);
        dialog.showAndWait().ifPresent(name -> {
            if (fileID == null) {
                statusLabel.setText("You must save the doc first");
                return;
            }
            new Thread(() -> {
                try {
                    FileHandler.renameFile(fileID, name);
                    javafx.application.Platform.runLater(() -> {
                        fileName = name;
                        statusLabel.setText("Renamed to: " + name);
                    });
                } catch (Exception e) {
                    javafx.application.Platform.runLater(() ->
                            statusLabel.setText("Rename failed: " + e.getMessage()));
                }
            }).start();
        });
    }

    @FXML
    public void deleteFile() {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete \"" + fileName + "\"?", ButtonType.YES, ButtonType.NO);
        confirm.setGraphic(null);
        confirm.showAndWait().ifPresent(btn -> {
            if (btn == ButtonType.YES) {
                // Fire server delete in background if a file is tracked
                if (fileID != null) {
                    String idToDelete = fileID;
                    new Thread(() -> {
                        try {
                            FileHandler.deleteFile(idToDelete);
                        } catch (Exception e) {
                            javafx.application.Platform.runLater(() ->
                                    statusLabel.setText("Server delete failed: " + e.getMessage()));
                        }
                    }).start();
                }
                fileID = null;
                SessionState.editorCode = null;
                SessionState.viewerCode = null;
                blockCRDT = new BlockCRDT();
                mapper    = new CRDTmapper(blockCRDT);
                undoManager.clear();
                blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
                fileName = "New";
                refreshView(0);
                updateUndoButtons();
                statusLabel.setText("File deleted :(");
            }
        });
    }

    @FXML
    public void showShareCodes() {
        String ec = SessionState.editorCode != null ? SessionState.editorCode : "N/A";
        String vc = SessionState.viewerCode != null ? SessionState.viewerCode : "N/A";
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Share Codes");
        alert.setHeaderText("Share these codes with collaborators:");
        alert.setContentText("Editor code:  " + ec + "\n\nViewer code:  " + vc +
                "\n\n(Viewers can read but not edit!)");
        alert.setGraphic(null);
        alert.showAndWait();
    }

    private void loadDocFromServer(String id) {
        try {
            BlockCRDT loaded = FileHandler.openFile(id);
            this.blockCRDT = loaded;
            this.mapper    = new CRDTmapper(blockCRDT);
            undoManager.clear();
            refreshView(0);
            updateUndoButtons();
        } catch (Exception e) {
            statusLabel.setText("Failed to load document");
            blockCRDT = new BlockCRDT();
            mapper    = new CRDTmapper(blockCRDT);
            blockCRDT.Insert(userId, blockCRDT.getRootID(), null);
        }
    }

    @FXML
    public void joinSession() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/JoinView.fxml"));
            Stage stage = (Stage) statusLabel.getScene().getWindow();
            stage.setScene(new Scene(loader.load(), 450, 320));
            stage.setTitle("Collaborative Text Editor");
        } catch (IOException e) {
            e.printStackTrace();
            statusLabel.setText("Failed to load join screen");
        }
    }

    private void refreshUsersList() {
        if (usersList != null) usersList.getItems().setAll(activeUsers.values());
    }

    private void updateUndoButtons() {
        if (undoBtn != null) undoBtn.setDisable(!undoManager.canUndo());
        if (redoBtn != null) redoBtn.setDisable(!undoManager.canRedo());
    }

    private void updatePreview() {
        if (previewPane == null) return;
        List<BlockNode> blocks = blockCRDT.getVisibleBlocks();
        StringBuilder html = new StringBuilder("<html><head><style>");
        html.append(".cursor { display: inline-block; width: 2px; height: 1.2em; vertical-align: middle; margin-left: -1px; margin-right: -1px; }");
        html.append(".cursor-red { background-color: #e53935; }");
        html.append(".cursor-blue { background-color: #1e88e5; }");
        html.append(".cursor-green { background-color: #43a047; }");
        html.append(".cursor-purple { background-color: #8e24aa; }");
        html.append("</style></head><body style='font-family:sans-serif;font-size:16px;padding:12px;'>");

        for (BlockNode block : blocks) {
            html.append("<p style='margin:0;padding:2px 0;'>");

            for (Map.Entry<Integer, String> entry : userCursors.entrySet()) {
                if (entry.getValue().equals(block.getContent().getRootID())) {
                    String color = activeUsers.get(entry.getKey());
                    String colorClass = "cursor-red";
                    if (color != null) {
                        if (color.contains("(blue)")) colorClass = "cursor-blue";
                        else if (color.contains("(green)")) colorClass = "cursor-green";
                        else if (color.contains("(purple)")) colorClass = "cursor-purple";
                    }
                    html.append("<span class='cursor ").append(colorClass).append("'></span>");
                }
            }

            List<CharNode> nodes = block.getContent().getVisibleNodes();
            if (nodes.isEmpty()) {
                html.append("&nbsp;");
            } else {
                for (CharNode node : nodes) {
                    String open = "", close = "";
                    if (node.isBold())   { open += "<b>";  close = "</b>"  + close; }
                    if (node.isItalic()) { open += "<i>";  close = "</i>"  + close; }
                    char c = node.getLetter();
                    String escaped = switch (c) {
                        case '&' -> "&amp;"; case '<' -> "&lt;"; case '>' -> "&gt;";
                        case ' ' -> "&nbsp;"; default -> String.valueOf(c);
                    };
                    html.append(open).append(escaped).append(close);

                    for (Map.Entry<Integer, String> entry : userCursors.entrySet()) {
                        if (entry.getValue().equals(node.getId())) {
                            String color = activeUsers.get(entry.getKey());
                            String colorClass = "cursor-red";
                            if (color != null) {
                                if (color.contains("(blue)")) colorClass = "cursor-blue";
                                else if (color.contains("(green)")) colorClass = "cursor-green";
                                else if (color.contains("(purple)")) colorClass = "cursor-purple";
                            }
                            html.append("<span class='cursor ").append(colorClass).append("'></span>");
                        }
                    }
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
            for (CharNode node : blocks.get(i).getContent().getVisibleNodes()) text.append(node.getLetter());
            if (i < blocks.size() - 1) text.append("\n");
        }
        String content = text.toString();
        if (!content.equals(textArea.getText())) {
            textArea.setText(content);
            textArea.positionCaret(Math.min(newCaretPos, content.length()));
        }
        updatePreview();
    }
}