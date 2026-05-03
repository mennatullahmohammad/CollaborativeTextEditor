package com.editor.network;
import com.editor.model.OperationMessage;
import com.editor.model.SessionState;

import org.java_websocket.client.WebSocketClient;
import org.java_websocket.handshake.ServerHandshake;

import com.fasterxml.jackson.databind.ObjectMapper;

import javafx.application.Platform;

import java.util.function.Consumer;
import java.net.URI;

public class EditorWebSocketClient extends WebSocketClient{
    private final ObjectMapper mapper = new ObjectMapper();
    private final Consumer<OperationMessage> onMessage;
    
    public EditorWebSocketClient(URI serverUri, Consumer<OperationMessage> onMessage){
        super(serverUri);
        this.onMessage=onMessage;
    }

    @Override
    public void onOpen(ServerHandshake handshake){
        OperationMessage op = new OperationMessage();
        op.setType("JOIN");
        op.setSessionCode(SessionState.sessionCode);
        op.setUserID(0); //TODO
        try{
            send(mapper.writeValueAsString(op));
        } catch(Exception e){
            e.printStackTrace();
        }
    }

    @Override
    public void onMessage(String message){
        try{
            OperationMessage op=mapper.readValue(message,OperationMessage.class);
            Platform.runLater(()->onMessage.accept(op));
        } catch(Exception e){
            e.printStackTrace();
        }
    }

    @Override
    public void onClose(int code, String reason, boolean remote){
        OperationMessage op=new OperationMessage();
        op.setType("DISCONNECTED");
        op.setUsername(reason!=null && !reason.isEmpty()?reason:"Connection closed");
        Platform.runLater(()->onMessage.accept(op));
    }

    @Override
    public void onError(Exception e){
        OperationMessage op=new OperationMessage();
        op.setType("ERROR");
        op.setUsername(e.getMessage()!=null?e.getMessage():"Unknown connection error");
        Platform.runLater(()->onMessage.accept(op));
    }

    public void sendOp(OperationMessage op){
        if(!isOpen()) return;
        try{
            op.setSessionCode(SessionState.sessionCode);
            op.setUserID(SessionState.userId);
            send(mapper.writeValueAsString(op));
        }catch(Exception e){
            e.printStackTrace();
        }
    }
}
