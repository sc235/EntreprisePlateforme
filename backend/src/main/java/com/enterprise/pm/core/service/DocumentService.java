package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.DocumentRepository;
import com.enterprise.pm.core.repository.DocumentVersionRepository;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.service.dto.DocumentResponse;
import com.enterprise.pm.core.service.dto.DocumentVersionResponse;
import com.enterprise.pm.core.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentVersionRepository documentVersionRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final StorageService storageService;

    @Transactional
    public DocumentResponse uploadDocument(Long projectId, MultipartFile file, User currentUser) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé"));

        verifyProjectAccess(project, currentUser);

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new IllegalArgumentException("Le nom du fichier est invalide");
        }

        // Store file physically
        String folder = "project-" + projectId;
        String storageKey = storageService.store(file, folder);

        // Check if document with same name already exists in project
        Optional<Document> existingDocOpt = documentRepository.findByProjectIdAndName(projectId, originalFilename);

        Document document;
        int newVersionNumber;

        if (existingDocOpt.isPresent()) {
            document = existingDocOpt.get();
            newVersionNumber = document.getCurrentVersion() + 1;
            document.setCurrentVersion(newVersionNumber);
            document.setCurrentStorageKey(storageKey);
            document.setUploadedBy(currentUser);
        } else {
            document = Document.builder()
                    .name(originalFilename)
                    .currentStorageKey(storageKey)
                    .currentVersion(1)
                    .project(project)
                    .uploadedBy(currentUser)
                    .build();
            newVersionNumber = 1;
        }

        Document savedDoc = documentRepository.save(document);

        DocumentVersion version = DocumentVersion.builder()
                .versionNumber(newVersionNumber)
                .storageKey(storageKey)
                .size(file.getSize())
                .document(savedDoc)
                .uploadedBy(currentUser)
                .build();

        documentVersionRepository.save(version);
        log.info("Document '{}' (version {}) enregistré avec succès par {}", originalFilename, newVersionNumber, currentUser.getEmail());

        return mapToResponse(savedDoc);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> getProjectDocuments(Long projectId, User currentUser) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Projet non trouvé"));

        verifyProjectAccess(project, currentUser);

        return documentRepository.findByProjectIdWithUploadedBy(projectId)
                .stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<DocumentVersionResponse> getDocumentVersions(Long documentId, User currentUser) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document non trouvé"));

        verifyProjectAccess(document.getProject(), currentUser);

        return documentVersionRepository.findByDocumentIdWithUploadedBy(documentId)
                .stream()
                .map(this::mapToVersionResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Resource downloadDocument(Long documentId, User currentUser) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document non trouvé"));

        verifyProjectAccess(document.getProject(), currentUser);

        return storageService.loadAsResource(document.getCurrentStorageKey());
    }

    @Transactional(readOnly = true)
    public Resource downloadDocumentVersion(Long versionId, User currentUser) {
        DocumentVersion version = documentVersionRepository.findById(versionId)
                .orElseThrow(() -> new ResourceNotFoundException("Version du document non trouvée"));

        verifyProjectAccess(version.getDocument().getProject(), currentUser);

        return storageService.loadAsResource(version.getStorageKey());
    }

    @Transactional
    public void deleteDocument(Long documentId, User currentUser) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document non trouvé"));

        // Only managers/admins can delete files
        verifyProjectManagerOrAdmin(document.getProject(), currentUser);

        // Fetch all versions to delete physically
        List<DocumentVersion> versions = documentVersionRepository.findByDocumentIdWithUploadedBy(documentId);
        for (DocumentVersion version : versions) {
            storageService.delete(version.getStorageKey());
        }

        documentRepository.delete(document);
        log.info("Document ID {} supprimé par {}", documentId, currentUser.getEmail());
    }

    private void verifyProjectAccess(Project project, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            return;
        }
        if (project.getManager() != null && project.getManager().getId().equals(user.getId())) {
            return;
        }
        boolean isMember = projectMemberRepository.existsByProjectIdAndUserId(project.getId(), user.getId());
        if (!isMember) {
            throw new AccessDeniedException("Accès refusé au projet");
        }
    }

    private void verifyProjectManagerOrAdmin(Project project, User user) {
        if (user.getRole() == Role.ADMIN || user.getRole() == Role.DIRECTOR) {
            return;
        }
        if (project.getManager() != null && project.getManager().getId().equals(user.getId())) {
            return;
        }
        throw new AccessDeniedException("Droits insuffisants pour gérer les fichiers de ce projet");
    }

    private DocumentResponse mapToResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getName(),
                document.getCurrentStorageKey(),
                document.getCurrentVersion(),
                document.getProject().getId(),
                document.getUploadedBy() != null ? document.getUploadedBy().getId() : null,
                document.getUploadedBy() != null ? document.getUploadedBy().getFirstName() + " " + document.getUploadedBy().getLastName() : "Système",
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }

    private DocumentVersionResponse mapToVersionResponse(DocumentVersion version) {
        return new DocumentVersionResponse(
                version.getId(),
                version.getVersionNumber(),
                version.getStorageKey(),
                version.getSize(),
                version.getUploadedBy() != null ? version.getUploadedBy().getId() : null,
                version.getUploadedBy() != null ? version.getUploadedBy().getFirstName() + " " + version.getUploadedBy().getLastName() : "Système",
                version.getUploadedAt()
        );
    }
}
