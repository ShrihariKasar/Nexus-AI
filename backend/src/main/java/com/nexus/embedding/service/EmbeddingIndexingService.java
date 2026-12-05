package com.nexus.embedding.service;

import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.service.AnalyticsEventService;
import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentChunk;
import com.nexus.document.entity.DocumentStatus;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.embedding.exception.EmbeddingServiceException;
import com.nexus.embedding.exception.QuotaExceededException;
import com.nexus.embedding.service.VectorStoreService.ChunkEmbeddingInput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class EmbeddingIndexingService {

    private static final Logger log = LoggerFactory.getLogger(EmbeddingIndexingService.class);

    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final TransactionTemplate transactionTemplate;
    private volatile java.time.Instant backgroundCooldownUntil = java.time.Instant.MIN;
    private AnalyticsEventService analyticsEventService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAnalyticsEventService(AnalyticsEventService analyticsEventService) {
        this.analyticsEventService = analyticsEventService;
    }

    public EmbeddingIndexingService(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService,
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            TransactionTemplate transactionTemplate
    ) {
        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.transactionTemplate = transactionTemplate;
    }

    public IndexingResult indexDocument(UUID documentId, boolean forceReindex) {
        DocumentSnapshot snapshot = transactionTemplate.execute(status -> {
            Document doc = documentRepository.findByIdWithKnowledgeBaseAndUser(documentId)
                    .orElseThrow(() -> new IllegalStateException("Document not found: " + documentId));
            List<DocumentChunk> chunks = chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(documentId);
            return new DocumentSnapshot(
                    doc.getId(),
                    doc.getKnowledgeBase().getId(),
                    doc.getStatus(),
                    chunks.stream().map(c -> new ChunkRef(c.getId(), c.getContent())).toList()
            );
        });

        if (snapshot == null) {
            return new IndexingResult(documentId, 0, 0, false);
        }

        if (snapshot.chunks().isEmpty()) {
            log.debug("Document {} has no chunks to index; keeping status {}", documentId, snapshot.status());
            return new IndexingResult(documentId, 0, 0, false);
        }

        if (forceReindex) {
            vectorStoreService.deleteByDocumentId(documentId);
        }

        String modelName = embeddingService.getModelName();
        Set<UUID> existingChunkIds = forceReindex
                ? Set.of()
                : vectorStoreService.findEmbeddedChunkIdsByDocumentId(documentId, modelName);

        List<ChunkRef> pendingChunks = snapshot.chunks().stream()
                .filter(c -> !existingChunkIds.contains(c.chunkId()))
                .toList();

        if (!pendingChunks.isEmpty()) {
            List<String> texts = pendingChunks.stream().map(ChunkRef::content).toList();
            List<float[]> embeddings = embeddingService.embedDocuments(texts);
            if (embeddings.size() != pendingChunks.size()) {
                throw new EmbeddingServiceException(
                        "Embedding count mismatch for document " + documentId, true);
            }

            List<ChunkEmbeddingInput> inputs = new ArrayList<>(pendingChunks.size());
            for (int i = 0; i < pendingChunks.size(); i++) {
                inputs.add(new ChunkEmbeddingInput(pendingChunks.get(i).chunkId(), embeddings.get(i)));
            }

            vectorStoreService.upsertChunkEmbeddings(
                    snapshot.documentId(),
                    snapshot.knowledgeBaseId(),
                    modelName,
                    inputs
            );
        }

        transactionTemplate.executeWithoutResult(status -> {
            Document doc = documentRepository.findById(documentId)
                    .orElseThrow(() -> new IllegalStateException("Document disappeared: " + documentId));
            doc.markIndexed();
            documentRepository.save(doc);
        });

        log.info("Indexed document {} ({} newly embedded, {} total chunks, model={})",
                documentId, pendingChunks.size(), snapshot.chunks().size(), modelName);
        if (analyticsEventService != null) {
            analyticsEventService.record(
                    null,
                    null,
                    snapshot.knowledgeBaseId(),
                    null,
                    AnalyticsEventType.DOCUMENT_INDEXED,
                    AnalyticsEventStatus.SUCCESS,
                    null,
                    snapshot.chunks().size(),
                    "doc-indexed-" + documentId,
                    null
            );
        }
        return new IndexingResult(documentId, pendingChunks.size(), snapshot.chunks().size(), true);
    }

    public int indexPendingProcessedDocuments(int maxDocuments) {
        java.time.Instant now = java.time.Instant.now();
        if (now.isBefore(backgroundCooldownUntil)) {
            return 0;
        }

        List<UUID> processedDocIds = transactionTemplate.execute(status ->
                documentRepository.findAllByStatus(DocumentStatus.PROCESSED).stream()
                        .limit(Math.max(1, maxDocuments))
                        .map(Document::getId)
                        .toList()
        );

        if (processedDocIds == null || processedDocIds.isEmpty()) {
            return 0;
        }

        int indexedCount = 0;
        for (UUID docId : processedDocIds) {
            try {
                IndexingResult result = indexDocument(docId, false);
                if (result.markedIndexed()) {
                    indexedCount++;
                }
            } catch (QuotaExceededException ex) {
                log.warn("Stopping pending document embedding pass due to Gemini free-tier quota limit: {}",
                        ex.getMessage());
                backgroundCooldownUntil = java.time.Instant.now().plusSeconds(60);
                break;
            } catch (EmbeddingServiceException ex) {
                log.warn("Deferring embedding for processed document {} (retryable={}): {}",
                        docId, ex.isRetryable(), ex.getMessage());
                if (!ex.isRetryable()) {
                    backgroundCooldownUntil = java.time.Instant.now().plusSeconds(60);
                    break;
                }
            } catch (Exception ex) {
                log.warn("Unexpected error indexing processed document {}: {}", docId, ex.getMessage());
            }
        }
        return indexedCount;
    }

    private record DocumentSnapshot(
            UUID documentId,
            UUID knowledgeBaseId,
            DocumentStatus status,
            List<ChunkRef> chunks
    ) {
    }

    private record ChunkRef(UUID chunkId, String content) {
    }

    public record IndexingResult(
            UUID documentId,
            int newlyEmbeddedChunks,
            int totalChunks,
            boolean markedIndexed
    ) {
    }
}
