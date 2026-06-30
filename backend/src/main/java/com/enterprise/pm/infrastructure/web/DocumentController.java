package com.enterprise.pm.infrastructure.web;

import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.service.DocumentService;
import com.enterprise.pm.core.service.dto.DocumentResponse;
import com.enterprise.pm.core.service.dto.DocumentVersionResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/projects/{projectId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<DocumentResponse> uploadDocument(
            @PathVariable Long projectId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal User currentUser) {
        log.info("Téléversement d'un fichier pour le projet {} par l'utilisateur {}", projectId, currentUser.getEmail());
        DocumentResponse response = documentService.uploadDocument(projectId, file, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/projects/{projectId}/documents")
    public ResponseEntity<List<DocumentResponse>> getProjectDocuments(
            @PathVariable Long projectId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération des documents pour le projet {} par l'utilisateur {}", projectId, currentUser.getEmail());
        List<DocumentResponse> response = documentService.getProjectDocuments(projectId, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/documents/{documentId}/versions")
    public ResponseEntity<List<DocumentVersionResponse>> getDocumentVersions(
            @PathVariable Long documentId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Récupération des versions pour le document {} par l'utilisateur {}", documentId, currentUser.getEmail());
        List<DocumentVersionResponse> response = documentService.getDocumentVersions(documentId, currentUser);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long documentId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Téléchargement du document actif {} par {}", documentId, currentUser.getEmail());
        Resource resource = documentService.downloadDocument(documentId, currentUser);
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .body(resource);
    }

    @GetMapping("/documents/versions/{versionId}/download")
    public ResponseEntity<Resource> downloadDocumentVersion(
            @PathVariable Long versionId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Téléchargement de la version historique {} par {}", versionId, currentUser.getEmail());
        Resource resource = documentService.downloadDocumentVersion(versionId, currentUser);
        
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + resource.getFilename() + "\"")
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_OCTET_STREAM_VALUE)
                .body(resource);
    }

    @DeleteMapping("/documents/{documentId}")
    public ResponseEntity<Void> deleteDocument(
            @PathVariable Long documentId,
            @AuthenticationPrincipal User currentUser) {
        log.info("Suppression du document {} par {}", documentId, currentUser.getEmail());
        documentService.deleteDocument(documentId, currentUser);
        return ResponseEntity.noContent().build();
    }
}
