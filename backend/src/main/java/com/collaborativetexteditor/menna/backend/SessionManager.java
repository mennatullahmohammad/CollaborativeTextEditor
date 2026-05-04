package com.collaborativetexteditor.menna.backend;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class SessionManager{
    private static final String[] CURSOR_COLORS = {"red", "blue", "green", "purple"};

    @Autowired
    SessionRepository sessionRepository;

    public static class UserInfo {
        public int userId;
        public String username;
        public String cursorColor;

        public UserInfo(int userId, String username, String cursorColor) {
            this.userId = userId;
            this.username = username;
            this.cursorColor = cursorColor;
        }
    }

    public static class Session {
            public String editorCode;
            public String viewerCode;
            public Map<Integer, UserInfo> editors = new ConcurrentHashMap<>();
            public Map<Integer, UserInfo> viewers = new ConcurrentHashMap<>();
            public int nextUserId = 1;
            public String documentId;

            public Session(String editorCode, String viewerCode, String documentId) {
                this.editorCode = editorCode;
                this.viewerCode = viewerCode;
                this.documentId = documentId;
            }

            public String getAvailableColor() {
                Set<String> usedColors = new HashSet<>();
                for (UserInfo u : editors.values())
                    usedColors.add(u.cursorColor);
                for (String color : CURSOR_COLORS)
                    if (!usedColors.contains(color))
                        return color;
                return null; // all 4 slots full
            }
    }

    private Map<String, Session> byEditorCode = new ConcurrentHashMap<>();
    private Map<String, Session> byViewerCode = new ConcurrentHashMap<>();

    public String[] createSession(String documentId){
        String editorCode = UUID.randomUUID().toString().substring(0, 8);
        String viewerCode = UUID.randomUUID().toString().substring(0, 8);
        Session session = new Session(editorCode, viewerCode, documentId);
        byEditorCode.put(editorCode, session);
        byViewerCode.put(viewerCode, session);
        return new String[]{editorCode, viewerCode};
    }

    public void createSessionWithCodes(String editorCode, String viewerCode, String documentId){
        Session session = new Session(editorCode, viewerCode, documentId);
        byEditorCode.put(editorCode, session);
        byViewerCode.put(viewerCode, session);
    }

    public UserInfo joinSession(String code){
        Session session = byEditorCode.get(code);
        boolean isEditor = false;
        if (session != null) {
            isEditor = true;
        }
        else {
            session = byViewerCode.get(code);
            if (session == null) {
                return null; //session does not exist
            }
        }

        int userId = session.nextUserId++;
        String username = "User" + userId;

        if (isEditor) {
            String color = session.getAvailableColor();
            if (color == null) {
                return null; // session full (4 editors max)
            }
            UserInfo user = new UserInfo(userId, username, color);
            session.editors.put(userId, user);
            return user;
        } else{
            UserInfo user = new UserInfo(userId, username, null); // no color for viewers
            session.viewers.put(userId, user);
            return user;
        }
    }

    public void leaveSession(String code, int userID){
        Session session = byEditorCode.getOrDefault(code, byViewerCode.get(code));
        if (session == null){
            return;
        }

        session.editors.remove(userID);
        session.viewers.remove(userID);
    }

    public boolean isEditor(String code, int userId){
        Session session = byEditorCode.get(code);
        if (session == null) return false;
        return session.editors.containsKey(userId);
    }

    public Session getSession(String code) {
        Session session = byEditorCode.get(code);
        if (session == null)
            session = byViewerCode.get(code);
        return session;
    }

    @PostConstruct
    public void loadSessionsFromDB(){
        List<SessionDocument> sessions = sessionRepository.findAll();
        for (SessionDocument session : sessions){
            createSessionWithCodes(session.getEditorCode(), session.getViewerCode(), session.getDocumentId());
        }
    }
}