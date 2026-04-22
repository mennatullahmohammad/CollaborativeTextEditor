package com.editor.ui;
import com.editor.crdt.CharCRDT;
import com.editor.crdt.CharNode;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import java.io.*;
import java.nio.file.*;

public class EditorController {

    @FXML private TextArea textArea;
    @FXML private Label statusLabel;
    @FXML private Button boldBtn;
    @FXML private Button italicBtn;

    private CharCRDT charCRDT = new CharCRDT();
    private int userId = 1; // hardcoded till integration
    private String lastParentId; // tracks cursor position in CRDT

    @FXML
    public void initialize() {
        lastParentId = charCRDT.getRootID(); // start after root

        // Listen for typed characters
        textArea.setOnKeyTyped(event -> {
            String ch = event.getCharacter();
            if (ch.isEmpty() || ch.charAt(0) < 32) return; // ignore control chars-> alt, ctrl etc...
            charCRDT.Insert(userId, lastParentId, ch.charAt(0),null);
            // TODO: send insert operation over WebSocket
        });

        // Listen for backspace
        textArea.setOnKeyPressed(event -> {
            switch (event.getCode()) {
                case BACK_SPACE -> {
                    // TODO: find the CharNode at cursor and call charCRDT.setDelete(node, true)
                }
            }
        });
    }

    @FXML
    public void onBold() {
        // TODO: get selected CharNodes and call charCRDT.setBold(node, true)
        System.out.println("Bold toggled");
    }

    @FXML
    public void onItalic() {
        // TODO: get selected CharNodes and call charCRDT.setItalic(node, true)
        System.out.println("Italic toggled");
    }

    @FXML
    public void onImport() {
        FileChooser fc = new FileChooser();
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text Files", "*.txt"));
        File file = fc.showOpenDialog(textArea.getScene().getWindow());
        if (file == null) return;
        try {
            String content = Files.readString(file.toPath());
            textArea.setText(content);
            // TODO: convert content into CRDT insertions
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
            Files.writeString(file.toPath(), textArea.getText());
            statusLabel.setText("Exported: " + file.getName());
        } catch (IOException e) {
            statusLabel.setText("Export failed: " + e.getMessage());
        }
    }
}