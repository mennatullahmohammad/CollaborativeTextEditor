package com.collaborativetexteditor.menna.backend;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import com.collaborativetexteditor.menna.backend.DocumentEntity;

@Repository
public interface DocumentRepository extends MongoRepository<DocumentEntity, String> {

    Optional<DocumentEntity> findByName(String name);
}
