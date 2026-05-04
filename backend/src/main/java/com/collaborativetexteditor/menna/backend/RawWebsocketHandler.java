package com.collaborativetexteditor.menna.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RawWebsocketHandler extends TextWebSocketHandler {

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private SessionManager sessionManager;

    private final ObjectMapper mapper = new ObjectMapper();

    private final Map<String, Map<String, WebSocketSession>> rooms = new ConcurrentHashMap<>();

    private final Map<String, String> sessionCodes = new ConcurrentHashMap<>();

    private final Map<String, Integer> userIds = new ConcurrentHashMap<>();

    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        OperationMessage op = mapper.readValue(message.getPayload(), OperationMessage.class);
        String type = op.getType();

        switch (type) {
            case "JOIN" -> handleJoin(session, op);
            case "LEAVE" -> handleLeave(session, op);
            case "CURSOR_UPDATE" -> handleCursor(session, op);
            default -> handleOperation(session, op);
        }
    }

    private void handleJoin(WebSocketSession session, OperationMessage op) throws Exception {
        String code = op.getSessionCode();

        SessionManager.UserInfo user = sessionManager.joinSession(code);
        if (user == null) {
            // invalid code or session full
            OperationMessage error = new OperationMessage();
            error.setType("ERROR");
            error.setUsername("Invalid code or session full");
            sendTo(session, error);
            return;
        }

        rooms.computeIfAbsent(code, k -> new ConcurrentHashMap<>()).put(session.getId(), session);
        sessionCodes.put(session.getId(), code);
        userIds.put(session.getId(), user.userId);

        OperationMessage ack = new OperationMessage();
        ack.setType("JOIN_ACK");
        ack.setUserID(user.userId);
        ack.setUsername(user.username);
        ack.setCursorColor(user.cursorColor != null ? user.cursorColor : "none");
        sendTo(session, ack);

        Optional<DocumentEntity> docById = documentRepository.findById(sessionManager.getSession(code).documentId);
        if (docById.isPresent()) {
            OperationMessage docMsg = new OperationMessage();
            docMsg.setType("DOCUMENT_STATE");
            docMsg.setCrdtState(docById.get().getCrdtState());
            sendTo(session, docMsg);
        }

        OperationMessage joined = new OperationMessage();
        joined.setType("USER_JOINED");
        joined.setUserID(user.userId);
        joined.setUsername(user.username);
        joined.setCursorColor(user.cursorColor != null ? user.cursorColor : "none");
        broadcast(code, session.getId(), joined);
    }

    private void handleLeave(WebSocketSession session, OperationMessage op) throws Exception {
        cleanup(session);
    }

    private void handleOperation(WebSocketSession session, OperationMessage op) throws Exception {
        String code = sessionCodes.get(session.getId());
        int userId = userIds.getOrDefault(session.getId(), -1);

        if (code == null) return;

        if (!sessionManager.isEditor(code, userId)) return;

        Optional<DocumentEntity> docById = documentRepository.findById(sessionManager.getSession(code).documentId);
        if (docById.isPresent() && op.getCrdtState() != null) {
            DocumentEntity document = docById.get();
            document.setCrdtState(op.getCrdtState());
            document.setLastModified(java.time.LocalDateTime.now());
            documentRepository.save(document);
        }
        broadcast(code, session.getId(), op);
    }

    private void handleCursor(WebSocketSession session, OperationMessage op) throws Exception {
        String code = sessionCodes.get(session.getId());
        if (code == null) return;
        broadcastAll(code, op);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        cleanup(session);
    }

    private void cleanup(WebSocketSession session) throws Exception {
        String code = sessionCodes.remove(session.getId());
        int userId = userIds.getOrDefault(session.getId(), -1);

        if (code != null) {
            sessionManager.leaveSession(code, userId);
            Map<String, WebSocketSession> room = rooms.get(code);
            if (room != null) room.remove(session.getId());
            if (room != null && room.isEmpty()) rooms.remove(code);

            OperationMessage left = new OperationMessage();
            left.setType("USER_LEFT");
            left.setUserID(userId);

            broadcast(code, session.getId(), left);
        }
        userIds.remove(session.getId());

        if (session.isOpen()) session.close();
    }


    private void sendTo(WebSocketSession session, OperationMessage payload) throws Exception {
        session.sendMessage(new TextMessage(mapper.writeValueAsString(payload)));
    }

    private void broadcast(String code, String excludeId, OperationMessage payload) throws Exception {
        Map<String, WebSocketSession> room = rooms.getOrDefault(code, Map.of());
        String json = mapper.writeValueAsString(payload);
        for (Map.Entry<String, WebSocketSession> entry : room.entrySet()) {
            if (!entry.getKey().equals(excludeId) && entry.getValue().isOpen())
                entry.getValue().sendMessage(new TextMessage(json));
        }
    }

    private void broadcastAll(String code, OperationMessage payload) throws Exception {
        Map<String, WebSocketSession> room = rooms.getOrDefault(code, Map.of());
        String json = mapper.writeValueAsString(payload);
        for (WebSocketSession s : room.values()) {
            if (s.isOpen())
                s.sendMessage(new TextMessage(json));
        }
    }

}