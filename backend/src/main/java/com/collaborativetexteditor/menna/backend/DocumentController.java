package com.collaborativetexteditor.menna.backend;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/document")
public class DocumentController {

    @Autowired
    DocumentRepository documentRepository;

    @PostMapping("/create")
    public ResponseEntity<String> createDocument(@RequestParam String name){
        DocumentEntity document = new DocumentEntity(name, "");
        documentRepository.save(document);
        return ResponseEntity.ok(document.getId());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentEntity> getDocumentById(@PathVariable("id") String id){
        return documentRepository.findById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/all")
    public ResponseEntity<List<DocumentEntity>> getAllDocuments(){
        return ResponseEntity.ok(documentRepository.findAll());
    }

    @PutMapping("/{id}/rename")
    public ResponseEntity<DocumentEntity> renameDocument(@PathVariable("id") String id, @RequestParam String name){
        Optional<DocumentEntity> doc = documentRepository.findById(id);
        if (doc.isEmpty()) return ResponseEntity.notFound().build();
        doc.get().setName(name);
        doc.get().setLastModified(java.time.LocalDateTime.now());
        return ResponseEntity.ok(documentRepository.save(doc.get()));
    }

    @PutMapping("/{id}/save")
    public ResponseEntity<DocumentEntity> saveCrdt(@PathVariable("id") String id, @RequestBody String crdtState){
        Optional<DocumentEntity> doc = documentRepository.findById(id);
        if (doc.isEmpty()) return ResponseEntity.notFound().build();
        doc.get().setCrdtState(crdtState);
        doc.get().setLastModified(java.time.LocalDateTime.now());
        return ResponseEntity.ok(documentRepository.save(doc.get()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocumentById(@PathVariable("id") String id){
        if(documentRepository.findById(id).isPresent()){
            documentRepository.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

//    @GetMapping("/{id}/export")
//    public ResponseEntity<String> exportDocument(@PathVariable String id) {
//        Optional<DocumentEntity> doc = documentRepository.findById(id);
//        if (doc.isEmpty()) return ResponseEntity.notFound().build();
//        return ResponseEntity.ok()
//                .header("Content-Disposition", "attachment; filename=\"document.txt\"")
//                .body(doc.get().getCrdtState());
//    }

    @PostMapping("/{id}/import")
    public ResponseEntity<DocumentEntity> importDocument(
            @PathVariable String id,
            @RequestBody String crdtState) {
        Optional<DocumentEntity> doc = documentRepository.findById(id);
        if (doc.isEmpty()) return ResponseEntity.notFound().build();
        doc.get().setCrdtState(crdtState);
        doc.get().setLastModified(java.time.LocalDateTime.now());
        return ResponseEntity.ok(documentRepository.save(doc.get()));
    }
}
