package com.collaborativetexteditor.menna.backend;

import java.time.LocalDateTime;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "documents")
public class DocumentEntity {

    @Id
    private String id;

    private String name;

    private String crdtState;

    private LocalDateTime createdAt;

    private LocalDateTime lastModified;

    public DocumentEntity(String name, String crdtState){
        this.name = name;
        this.crdtState = crdtState;
        this.createdAt = LocalDateTime.now();
        this.lastModified = LocalDateTime.now();
    }

    public String getId() {
        return id;
    }

    public LocalDateTime getLastModified() {
        return lastModified;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getName() {
        return name;
    }

    public String getCrdtState() {
        return crdtState;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setCrdtState(String crdtState) {
        this.crdtState = crdtState;
    }

    public void setLastModified(LocalDateTime lastModified) {
        this.lastModified = lastModified;
    }
}
