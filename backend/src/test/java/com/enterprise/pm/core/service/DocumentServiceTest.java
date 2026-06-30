package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.*;
import com.enterprise.pm.core.repository.DocumentRepository;
import com.enterprise.pm.core.repository.DocumentVersionRepository;
import com.enterprise.pm.core.repository.ProjectMemberRepository;
import com.enterprise.pm.core.repository.ProjectRepository;
import com.enterprise.pm.core.service.dto.DocumentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private DocumentVersionRepository documentVersionRepository;

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private ProjectMemberRepository projectMemberRepository;

    @Mock
    private StorageService storageService;

    @InjectMocks
    private DocumentService documentService;

    private User manager;
    private User employee;
    private Project project;
    private MockMultipartFile mockFile;

    @BeforeEach
    void setUp() {
        manager = User.builder()
                .id(1L)
                .email("manager@enterprise.com")
                .role(Role.PROJECT_MANAGER)
                .build();

        employee = User.builder()
                .id(2L)
                .email("employee@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        project = Project.builder()
                .id(10L)
                .name("Projet Documents")
                .manager(manager)
                .build();

        mockFile = new MockMultipartFile(
                "file",
                "specifications.pdf",
                "application/pdf",
                "Contenu de test de specifications".getBytes()
        );
    }

    @Test
    void uploadDocument_NewFile_Success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);
        when(storageService.store(any(), anyString())).thenReturn("project-10/uuid_specifications.pdf");
        when(documentRepository.findByProjectIdAndName(10L, "specifications.pdf")).thenReturn(Optional.empty());
        when(documentRepository.save(any(Document.class))).thenAnswer(invocation -> {
            Document doc = invocation.getArgument(0);
            doc.setId(100L);
            return doc;
        });

        DocumentResponse response = documentService.uploadDocument(10L, mockFile, employee);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals("specifications.pdf", response.name());
        assertEquals(1, response.currentVersion());
        verify(documentRepository, times(1)).save(any(Document.class));
        verify(documentVersionRepository, times(1)).save(any(DocumentVersion.class));
        verify(storageService, times(1)).store(any(), eq("project-10"));
    }

    @Test
    void uploadDocument_ExistingFile_CreatesNewVersion() {
        Document existingDoc = Document.builder()
                .id(100L)
                .name("specifications.pdf")
                .currentStorageKey("project-10/v1_specifications.pdf")
                .currentVersion(1)
                .project(project)
                .build();

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 2L)).thenReturn(true);
        when(storageService.store(any(), anyString())).thenReturn("project-10/uuid_v2_specifications.pdf");
        when(documentRepository.findByProjectIdAndName(10L, "specifications.pdf")).thenReturn(Optional.of(existingDoc));
        when(documentRepository.save(any(Document.class))).thenReturn(existingDoc);

        DocumentResponse response = documentService.uploadDocument(10L, mockFile, employee);

        assertNotNull(response);
        assertEquals(100L, response.id());
        assertEquals(2, response.currentVersion());
        assertEquals("project-10/uuid_v2_specifications.pdf", response.currentStorageKey());
        verify(documentRepository, times(1)).save(any(Document.class));
        verify(documentVersionRepository, times(1)).save(any(DocumentVersion.class));
    }

    @Test
    void uploadDocument_NoAccess_ThrowsException() {
        User outsider = User.builder()
                .id(99L)
                .email("outsider@enterprise.com")
                .role(Role.EMPLOYEE)
                .build();

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectMemberRepository.existsByProjectIdAndUserId(10L, 99L)).thenReturn(false);

        assertThrows(AccessDeniedException.class, () ->
                documentService.uploadDocument(10L, mockFile, outsider)
        );
    }

    @Test
    void deleteDocument_Success() {
        Document doc = Document.builder()
                .id(100L)
                .name("specifications.pdf")
                .project(project)
                .build();

        DocumentVersion v1 = DocumentVersion.builder().id(200L).storageKey("key1").build();
        DocumentVersion v2 = DocumentVersion.builder().id(201L).storageKey("key2").build();

        when(documentRepository.findById(100L)).thenReturn(Optional.of(doc));
        when(documentVersionRepository.findByDocumentIdWithUploadedBy(100L)).thenReturn(List.of(v1, v2));

        documentService.deleteDocument(100L, manager);

        verify(storageService, times(1)).delete("key1");
        verify(storageService, times(1)).delete("key2");
        verify(documentRepository, times(1)).delete(doc);
    }
}
