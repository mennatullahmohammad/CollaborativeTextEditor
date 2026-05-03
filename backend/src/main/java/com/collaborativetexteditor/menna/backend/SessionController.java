package com.collaborativetexteditor.menna.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Optional;

@RestController
@RequestMapping("/api/session")
public class SessionController {

    @Autowired
    private SessionManager sessionManager;

    @Autowired
    SessionRepository sessionRepository;

    @Autowired
    DocumentRepository documentRepository;

    public static class Response {
        public String[] codes;
        public String documentId;
        Response(String[] sessionCodes, String docId){
            this.codes = sessionCodes;
            this.documentId = docId;
        }
    }

    @PostMapping("/create")
    public ResponseEntity<Response> createSession(){
        DocumentEntity documentEntity = new DocumentEntity("", "");
        documentRepository.save(documentEntity);
        String[] codes = sessionManager.createSession(documentEntity.getId());
        SessionDocument sessionDocument = new SessionDocument(codes[0], codes[1], documentEntity.getId());
        sessionRepository.save(sessionDocument);
        Response createResponse = new Response(codes, documentEntity.getId());
        return ResponseEntity.ok(createResponse);
    }

    @GetMapping("/{code}/join")
    public ResponseEntity<SessionDocument> getSession(@PathVariable String code) {
        Optional<SessionDocument> byEditor = sessionRepository.findByEditorCode(code);
        if (byEditor.isPresent()) {
            return ResponseEntity.ok(byEditor.get());
        }

        Optional<SessionDocument> byViewer = sessionRepository.findByViewerCode(code);
        if (byViewer.isPresent()) {
            return ResponseEntity.ok(byViewer.get());
        }

        return ResponseEntity.notFound().build();
    }
}
