package com.collaborativetexteditor.menna.backend;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.collaborativetexteditor.menna.backend.SessionDocument;

@Repository
public interface SessionRepository extends MongoRepository<SessionDocument, String> {

    Optional<SessionDocument> findByEditorCode(String code);

    Optional<SessionDocument> findByViewerCode(String code);
}
