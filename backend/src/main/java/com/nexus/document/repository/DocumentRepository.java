package com.nexus.document.repository;

import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID>, JpaSpecificationExecutor<Document> {

    Optional<Document> findByIdAndKnowledgeBaseId(UUID id, UUID knowledgeBaseId);

    Optional<Document> findByIdAndUploadedById(UUID id, UUID uploadedById);

    @Query("""
            SELECT d FROM Document d
            JOIN FETCH d.knowledgeBase kb
            JOIN FETCH d.uploadedBy u
            WHERE d.id = :id
            """)
    Optional<Document> findByIdWithKnowledgeBaseAndUser(@Param("id") UUID id);

    boolean existsByKnowledgeBaseIdAndChecksum(UUID knowledgeBaseId, String checksum);

    List<Document> findAllByStatus(DocumentStatus status);

    long countByUploadedById(UUID uploadedById);

    @Query("SELECT COALESCE(SUM(d.fileSize), 0) FROM Document d WHERE d.uploadedBy.id = :userId")
    long sumFileSizeByUploadedById(@Param("userId") UUID userId);

    List<Document> findTop5ByUploadedByIdOrderByCreatedAtDesc(UUID uploadedById);
}
