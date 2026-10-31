package com.nexus.repository;

import com.nexus.entity.DocumentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, UUID> {
    List<DocumentChunk> findByDocumentIdOrderByChunkIndexAsc(UUID documentId);
    long countByDocumentId(UUID documentId);

    @Modifying
    @Query("DELETE FROM DocumentChunk c WHERE c.document.id = :documentId")
    void deleteByDocumentId(@Param("documentId") UUID documentId);

    @Query(value = "SELECT * FROM document_chunks c " +
                   "WHERE c.workspace_id = :workspaceId AND c.knowledge_base_id = :kbId " +
                   "ORDER BY c.embedding <=> cast(:vectorStr as vector) ASC " +
                   "LIMIT :topK", nativeQuery = true)
    List<DocumentChunk> findTopKSimilarChunks(
            @Param("workspaceId") UUID workspaceId,
            @Param("kbId") UUID kbId,
            @Param("vectorStr") String vectorStr,
            @Param("topK") int topK
    );

    List<DocumentChunk> findByWorkspaceIdAndKnowledgeBaseId(UUID workspaceId, UUID knowledgeBaseId);
}
