package com.enterprise.pm.core.repository;

import com.enterprise.pm.core.domain.DocumentVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, Long> {

    @Query("SELECT dv FROM DocumentVersion dv LEFT JOIN FETCH dv.uploadedBy WHERE dv.document.id = :documentId ORDER BY dv.versionNumber DESC")
    List<DocumentVersion> findByDocumentIdWithUploadedBy(@Param("documentId") Long documentId);
}
