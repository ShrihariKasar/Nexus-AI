package com.nexus.repository;

import com.nexus.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DocumentRepository extends JpaRepository<Document, UUID> {
    List<Document> findByKnowledgeBaseIdOrderByCreatedAtDesc(UUID knowledgeBaseId);
    List<Document> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);
    List<Document> findTop5ByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);
    Optional<Document> findByIdAndWorkspaceId(UUID id, UUID workspaceId);
    Optional<Document> findByWorkspaceIdAndFileHash(UUID workspaceId, String fileHash);
    long countByWorkspaceId(UUID workspaceId);
    long countByKnowledgeBaseId(UUID knowledgeBaseId);

    @Query("SELECT COALESCE(SUM(d.fileSizeBytes), 0) FROM Document d WHERE d.workspace.id = :workspaceId")
    Long sumStorageBytesByWorkspaceId(@Param("workspaceId") UUID workspaceId);

    @Query("SELECT d.processingStatus, COUNT(d) FROM Document d WHERE d.workspace.id = :workspaceId GROUP BY d.processingStatus")
    List<Object[]> countByStatusInWorkspace(@Param("workspaceId") UUID workspaceId);
}
