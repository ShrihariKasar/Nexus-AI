package com.nexus.embedding.service;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class VectorStoreService {

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public VectorStoreService(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void upsertChunkEmbeddings(
            UUID documentId,
            UUID knowledgeBaseId,
            String modelName,
            List<ChunkEmbeddingInput> items
    ) {
        if (items == null || items.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO document_chunk_embeddings (
                    id, chunk_id, document_id, knowledge_base_id, embedding, model_name
                ) VALUES (
                    :id, :chunkId, :documentId, :knowledgeBaseId, CAST(:embedding AS vector), :modelName
                )
                ON CONFLICT (chunk_id) DO UPDATE SET
                    document_id       = EXCLUDED.document_id,
                    knowledge_base_id = EXCLUDED.knowledge_base_id,
                    embedding         = EXCLUDED.embedding,
                    model_name        = EXCLUDED.model_name,
                    updated_at        = CURRENT_TIMESTAMP
                """;

        MapSqlParameterSource[] batchParams = items.stream()
                .map(item -> new MapSqlParameterSource()
                        .addValue("id", UUID.randomUUID())
                        .addValue("chunkId", item.chunkId())
                        .addValue("documentId", documentId)
                        .addValue("knowledgeBaseId", knowledgeBaseId)
                        .addValue("embedding", toPgVectorLiteral(item.embedding()))
                        .addValue("modelName", modelName))
                .toArray(MapSqlParameterSource[]::new);

        jdbcTemplate.batchUpdate(sql, batchParams);
    }

    @Transactional(readOnly = true)
    public Set<UUID> findEmbeddedChunkIdsByDocumentId(UUID documentId, String modelName) {
        String sql = """
                SELECT chunk_id
                FROM document_chunk_embeddings
                WHERE document_id = :documentId
                  AND model_name = :modelName
                """;
        List<UUID> ids = jdbcTemplate.query(
                sql,
                new MapSqlParameterSource()
                        .addValue("documentId", documentId)
                        .addValue("modelName", modelName),
                (rs, rowNum) -> rs.getObject("chunk_id", UUID.class)
        );
        return new HashSet<>(ids);
    }

    @Transactional
    public int deleteByDocumentId(UUID documentId) {
        String sql = "DELETE FROM document_chunk_embeddings WHERE document_id = :documentId";
        return jdbcTemplate.update(sql, new MapSqlParameterSource("documentId", documentId));
    }

    @Transactional(readOnly = true)
    public List<SemanticSearchHit> searchSimilar(
            float[] queryVector,
            UUID userId,
            UUID tenantOrgId,
            UUID knowledgeBaseId,
            int topK,
            double similarityThreshold
    ) {
        String sql = """
                SELECT
                    d.id AS document_id,
                    d.original_filename AS document_name,
                    c.id AS chunk_id,
                    c.content AS excerpt,
                    c.page_number AS page_number,
                    d.knowledge_base_id AS knowledge_base_id,
                    (1.0 - (e.embedding <=> CAST(:queryVector AS vector))) AS similarity_score
                FROM document_chunk_embeddings e
                INNER JOIN document_chunks c ON c.id = e.chunk_id
                INNER JOIN documents d ON d.id = e.document_id
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                WHERE d.status = 'INDEXED'
                  AND kb.status = 'ACTIVE'
                  AND (:knowledgeBaseId::uuid IS NULL OR kb.id = :knowledgeBaseId)
                  AND (
                      (:tenantOrgId::uuid IS NULL AND (
                          kb.organization_id IS NULL
                          OR EXISTS (
                              SELECT 1 FROM organization_members om
                              WHERE om.organization_id = kb.organization_id
                                AND om.user_id = :userId
                                AND om.status = 'ACTIVE'
                          )
                      ))
                      OR (
                          :tenantOrgId::uuid IS NOT NULL
                          AND kb.organization_id = :tenantOrgId
                          AND EXISTS (
                              SELECT 1 FROM organization_members om
                              WHERE om.organization_id = kb.organization_id
                                AND om.user_id = :userId
                                AND om.status = 'ACTIVE'
                          )
                      )
                  )
                  AND (
                      kb.created_by = :userId
                      OR d.uploaded_by = :userId
                      OR (
                          kb.workspace_id IS NOT NULL
                          AND EXISTS (
                              SELECT 1 FROM workspace_members wm
                              WHERE wm.workspace_id = kb.workspace_id
                                AND wm.user_id = :userId
                          )
                      )
                  )
                  AND (1.0 - (e.embedding <=> CAST(:queryVector AS vector))) >= :similarityThreshold
                ORDER BY e.embedding <=> CAST(:queryVector AS vector) ASC
                LIMIT :topK
                """;

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("queryVector", toPgVectorLiteral(queryVector))
                .addValue("userId", userId)
                .addValue("tenantOrgId", tenantOrgId)
                .addValue("knowledgeBaseId", knowledgeBaseId)
                .addValue("similarityThreshold", similarityThreshold)
                .addValue("topK", topK);

        return jdbcTemplate.query(sql, params, (rs, rowNum) -> new SemanticSearchHit(
                rs.getObject("document_id", UUID.class),
                rs.getString("document_name"),
                rs.getObject("chunk_id", UUID.class),
                rs.getString("excerpt"),
                (Integer) rs.getObject("page_number"),
                rs.getDouble("similarity_score"),
                rs.getObject("knowledge_base_id", UUID.class)
        ));
    }

    static String toPgVectorLiteral(float[] vector) {
        if (vector == null || vector.length == 0) {
            throw new IllegalArgumentException("Embedding vector must not be empty");
        }
        StringBuilder sb = new StringBuilder(vector.length * 10);
        sb.append('[');
        for (int i = 0; i < vector.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(vector[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    public record ChunkEmbeddingInput(UUID chunkId, float[] embedding) {
    }

    public record SemanticSearchHit(
            UUID documentId,
            String documentName,
            UUID chunkId,
            String excerpt,
            Integer pageNumber,
            double similarityScore,
            UUID knowledgeBaseId
    ) {
    }
}
