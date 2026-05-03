package com.collaborativetexteditor.menna.backend;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "sessions")
public class SessionDocument {

    @Id
    private String id;

    private String editorCode;

    private String viewerCode;

    private String documentId;

    public SessionDocument(String editorCode, String viewerCode, String documentId) {
        this.editorCode = editorCode;
        this.viewerCode = viewerCode;
        this.documentId = documentId;
    }


    public String getEditorCode() {
        return editorCode;
    }

    public String getId() {
        return id;
    }

    public String getViewerCode() {
        return viewerCode;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }
}
