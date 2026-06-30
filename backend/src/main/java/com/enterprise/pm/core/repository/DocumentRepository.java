package com.enterprise.pm.core.repository;

import com.enterprise.pm.core.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Long> {

    @Query("SELECT d FROM Document d LEFT JOIN FETCH d.uploadedBy WHERE d.project.id = :projectId ORDER BY d.updatedAt DESC")
    List<Document> findByProjectIdWithUploadedBy(@Param("projectId") Long projectId);

    Optional<Document> findByProjectIdAndName(Long projectId, String name);
}
