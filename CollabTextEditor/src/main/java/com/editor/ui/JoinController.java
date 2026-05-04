package com.editor.ui;

import com.editor.model.SessionState;
import com.fasterxml.jackson.databind.JsonNode; 
import com.fasterxml.jackson.databind.ObjectMapper;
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
    @FXML private Button createBtn;
    @FXML private Label errorLabel;

    private final ObjectMapper mapper=new ObjectMapper();

    @FXML
    public void handleCreate(){
        createBtn.setDisable(true);
        errorLabel.setText("");

        new Thread(()->{
            try{
                HttpClient client = HttpClient.newHttpClient();
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create("https://july-bronco-exciting.ngrok-free.dev/api/session/create"))
                        .POST(HttpRequest.BodyPublishers.noBody())
                        .build();
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

                if(response.statusCode() != 200){
                    Platform.runLater(()->{
                        createBtn.setDisable(false);
                        errorLabel.setText("Could not create session. Is the server running?");
                    });
                    return;
                }

                JsonNode json = mapper.readTree(response.body());
                String editorCode = json.path("codes").get(0).asText();
                String viewerCode = json.path("codes").get(1).asText();

                Platform.runLater(()->{
                    createBtn.setDisable(false);
                    openEditorPage(editorCode, true, editorCode, viewerCode);
                });

            }catch(Exception e){
                e.printStackTrace();
                Platform.runLater(()->{
                    createBtn.setDisable(false);
                    errorLabel.setText("Could not connect to server. Is it running?");
                });
            }
        }).start();
    }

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
            try {
                SessionInfo info = fetchSessionInfo(code);
                Platform.runLater(()->{
                    joinBtn.setDisable(false);
                    if(info == null){
                        errorLabel.setText("Session not found. Check the code and try again.");
                        return;
                    }
                    boolean isEditor = code.equals(info.editorCode);
                    openEditorPage(code, isEditor, info.editorCode, info.viewerCode);
                });
            } catch (Exception e) {
                Platform.runLater(() -> {
                    joinBtn.setDisable(false);
                    errorLabel.setText("Session not found");
                });
            }
        }).start();
    }

    private SessionInfo fetchSessionInfo(String code){
        try{
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                                  .uri(URI.create("https://july-bronco-exciting.ngrok-free.dev/api/session/" + code + "/join"))
                                  .GET()
                                  .build();
            HttpResponse<String> response = client.send(request,HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()!=200) return null;

            JsonNode json = mapper.readTree(response.body());
            SessionInfo info=new SessionInfo();
            info.editorCode=json.path("editorCode").asText();
            info.viewerCode=json.path("viewerCode").asText();
            info.documentId=json.path("documentId").asText();
            return info;
        }catch(Exception e){
            e.printStackTrace();
            return null;
        }
    }

    private void openEditorPage(String code, boolean isEditor, String editorCode, String viewerCode){
        try{
            SessionState.sessionCode=code;
            SessionState.isEditor=isEditor;
            SessionState.editorCode=editorCode;
            SessionState.viewerCode=viewerCode;
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/ui/EditorView.fxml"));
            Stage stage = (Stage) joinBtn.getScene().getWindow();
            stage.setScene(new Scene(loader.load(),900,650));
            stage.setTitle("Collaborative Text Editor — " + code);
        }catch(Exception e){
            e.printStackTrace();
            errorLabel.setText("Error: " + e.getMessage());
        }
    }

    private static class SessionInfo{
        String editorCode;
        String viewerCode;
        String documentId;
    }
}
