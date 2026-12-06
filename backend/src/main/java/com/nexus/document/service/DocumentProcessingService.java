package com.nexus.document.service;

import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentChunk;
import com.nexus.document.entity.DocumentProcessingJob;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentProcessingJobRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.document.service.DocumentChunkingService.ChunkPayload;
import com.nexus.document.service.DocumentExtractionService.ExtractedDocument;
import com.nexus.document.service.DocumentProcessingJobService.ClaimedJob;
import com.nexus.document.storage.DocumentStorageService;
import com.nexus.embedding.service.EmbeddingIndexingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);

    private final DocumentProcessingJobService jobService;
    private final DocumentStorageService storageService;
    private final DocumentExtractionService extractionService;
    private final DocumentChunkingService chunkingService;
    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository chunkRepository;
    private final DocumentProcessingJobRepository jobRepository;
    private final TransactionTemplate transactionTemplate;
    private final EmbeddingIndexingService embeddingIndexingService;
    private SensitiveDataGuard sensitiveDataGuard;

    @Autowired(required = false)
    public void setSensitiveDataGuard(SensitiveDataGuard sensitiveDataGuard) {
        this.sensitiveDataGuard = sensitiveDataGuard;
    }

    public DocumentProcessingService(
            DocumentProcessingJobService jobService,
            DocumentStorageService storageService,
            DocumentExtractionService extractionService,
            DocumentChunkingService chunkingService,
            DocumentRepository documentRepository,
            DocumentChunkRepository chunkRepository,
            DocumentProcessingJobRepository jobRepository,
            TransactionTemplate transactionTemplate,
            EmbeddingIndexingService embeddingIndexingService
    ) {
        this.jobService = jobService;
        this.storageService = storageService;
        this.extractionService = extractionService;
        this.chunkingService = chunkingService;
        this.documentRepository = documentRepository;
        this.chunkRepository = chunkRepository;
        this.jobRepository = jobRepository;
        this.transactionTemplate = transactionTemplate;
        this.embeddingIndexingService = embeddingIndexingService;
    }

    public void processJob(UUID jobId) {
        Optional<ClaimedJob> claimedOpt = jobService.claimJobForProcessing(jobId);
        if (claimedOpt.isEmpty()) {
            return;
        }
        ClaimedJob job = claimedOpt.get();

        try {
            // Execute MinIO download + Tika extraction + chunking OUTSIDE any DB transaction
            ExtractedDocument extracted;
            try (InputStream contentStream = storageService.download(job.storageKey())) {
                extracted = extractionService.extract(contentStream, job.fileExtension(), job.originalFilename());
            }

            List<ChunkPayload> chunkPayloads = chunkingService.chunk(extracted.segments());

            // Persist chunks and update document + job status in a short transaction
            transactionTemplate.executeWithoutResult(status -> {
                Document document = documentRepository.findById(job.documentId())
                        .orElseThrow(() -> new IllegalStateException("Document disappeared: " + job.documentId()));
                DocumentProcessingJob processingJob = jobRepository.findById(job.jobId())
                        .orElseThrow(() -> new IllegalStateException("Job disappeared: " + job.jobId()));

                chunkRepository.deleteAllByDocumentId(document.getId());

                List<DocumentChunk> entities = chunkPayloads.stream()
                        .map(payload -> new DocumentChunk(
                                document,
                                payload.chunkIndex(),
                                sensitiveDataGuard != null
                                        ? sensitiveDataGuard.redactSecrets(payload.content())
                                        : payload.content(),
                                payload.tokenCount(),
                                payload.pageNumber(),
                                buildChunkMetadata(job, payload, extracted.metadata())
                        ))
                        .toList();

                chunkRepository.saveAll(entities);
                document.markProcessed(entities.size(), extracted.totalPages());
                processingJob.markCompleted();

                documentRepository.save(document);
                jobRepository.save(processingJob);
            });

            log.info("Processed document {} into {} chunks", job.documentId(), chunkPayloads.size());

            try {
                embeddingIndexingService.indexDocument(job.documentId(), true);
            } catch (Exception embeddingEx) {
                log.warn("Embedding indexing deferred for document {} (keeping PROCESSED status): {}",
                        job.documentId(), embeddingEx.getMessage());
            }
        } catch (Exception ex) {
            log.warn("Document processing failed for document {} (job {}): {}",
                    job.documentId(), job.jobId(), ex.getMessage());
            jobService.handleFailure(job.jobId(), ex.getMessage());
        }
    }

    private static Map<String, Object> buildChunkMetadata(
            ClaimedJob job,
            ChunkPayload payload,
            Map<String, String> docMetadata
    ) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("filename", job.originalFilename());
        meta.put("documentId", job.documentId().toString());
        meta.put("knowledgeBaseId", job.knowledgeBaseId().toString());
        meta.put("chunkIndex", payload.chunkIndex());
        if (job.contentType() != null) {
            meta.put("contentType", job.contentType());
        }
        if (payload.pageNumber() != null) {
            meta.put("pageNumber", payload.pageNumber());
        }
        if (docMetadata != null && !docMetadata.isEmpty()) {
            meta.putAll(docMetadata);
        }
        return meta;
    }
}
