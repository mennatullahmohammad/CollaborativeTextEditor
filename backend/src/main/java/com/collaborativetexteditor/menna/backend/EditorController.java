package com.collaborativetexteditor.menna.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;
import java.util.HashMap;
import java.util.Map;

@Controller
public class EditorController {
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private SessionManager sessionManager;

    @MessageMapping("/join")
    public void handleJoin(OperationMessage message){
        String code = message.getSessionCode();
        SessionManager.UserInfo user = sessionManager.joinSession(code);
        if (user == null) {
            // invalid code or session full
            messagingTemplate.convertAndSend("/topic/error/" + code, "Invalid code or session full");
            return;
        }
        OperationMessage response = new OperationMessage();
        response.setType("JOIN_ACK");
        response.setUserID(user.userId);
        response.setSessionCode(code);
        response.setUsername(user.username);
        response.setCursorColor(user.cursorColor);
        messagingTemplate.convertAndSend("/topic/user/" + user.userId, response);

        // notify everyone else in the session that a new user joined
        message.setType("USER_JOINED");
        messagingTemplate.convertAndSend("/topic/session/" + code, message);
    }

    @MessageMapping("/leave")
    public void handleLeave(OperationMessage message){
        String code = message.getSessionCode();
        int userId = message.getUserID();

        sessionManager.leaveSession(code, userId);

        message.setType("USER_LEFT");
        messagingTemplate.convertAndSend("/topic/session/" + code, message);
    }

    @MessageMapping("/cursor")
    public void handleCursor(OperationMessage message) {
        String code = message.getSessionCode();
        messagingTemplate.convertAndSend("/topic/session/" + code, message);
    }

    @MessageMapping("/operation")
    public void handleOperation(OperationMessage message) {
        String code = message.getSessionCode();
        int userId = message.getUserID();

        if (!sessionManager.isEditor(code, userId))
            return;

        messagingTemplate.convertAndSend("/topic/session/" + code, message);
    }
}