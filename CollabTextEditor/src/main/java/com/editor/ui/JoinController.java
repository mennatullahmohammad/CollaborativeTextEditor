package com.editor.ui;

import com.editor.model.SessionState;
import com.editor.service.FileHandler;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import com.editor.service.SessionDocument;
import javafx.stage.Stage;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class JoinController {
    @FXML private TextField codeField;
    @FXML private Button joinBtn;
    @FXML private Label errorLabel;

    @FXML
    public void handleJoinClicked(){
        String code = codeField.getText().trim();

        if(code.isEmpty()){
            errorLabel.setText("Please enter a session code.");
            return;
        }

        joinBtn.setDisable(true);
        errorLabel.setText("");

        new Thread(()->{try {
            SessionDocument doc = FileHandler.joinByCode(code);
            boolean isEditor = code.equals(doc.editorCode);

            Platform.runLater(() -> {
                joinBtn.setDisable(false);

                SessionState.sessionCode = code;
                SessionState.isEditor= isEditor;
                openEditorPage(code);
            });

        } catch (Exception e) {
            Platform.runLater(() -> {
                joinBtn.setDisable(false);
                errorLabel.setText("Session not found");
            });
        }
        }).start();
    }

    private void openEditorPage(String code){
        try{
            SessionState.sessionCode=code;
            SessionState.isEditor=true;
            
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/EditorView.fxml"));
            Stage stage = (Stage) joinBtn.getScene().getWindow();
            stage.setScene(new Scene(loader.load(),900,650));
            stage.setTitle("Collaborative Text Editor — " + code);
        }catch(IOException e){
            errorLabel.setText("Failed to open editor.");
        }
    }
}
