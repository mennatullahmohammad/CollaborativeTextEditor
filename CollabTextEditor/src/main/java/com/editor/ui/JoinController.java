package com.editor.ui;

import com.editor.model.SessionState;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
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

        new Thread(()->{
            boolean exists = validateSessionCode(code);
            Platform.runLater(()->{
                joinBtn.setDisable(false);
                if(!exists){
                    errorLabel.setText("Session not found. Check the code and try again.");
                    return;
                }
                //TODO: connect the webseocket and send join message
                openEditorPage(code);
            });
        }).start();
    }

    private boolean validateSessionCode(String code){
        try{
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                                  .uri(URI.create("http://localhost:8080/api/session/" + code + "/exists"))
                                  .GET()
                                  .build();
            HttpResponse<String> response = client.send(request,HttpResponse.BodyHandlers.ofString());
            return response.body().trim().equals("true");
        }catch(Exception e){
            return false;
        }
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
