package com.nexus.document.service;

import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.service.AnalyticsEventService;
import com.nexus.common.exception.BusinessException;
import com.nexus.document.config.DocumentProperties;
import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentProcessingJob;
import com.nexus.document.entity.JobStatus;
import com.nexus.document.repository.DocumentProcessingJobRepository;
import com.nexus.document.repository.DocumentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class DocumentProcessingJobService {

    private final DocumentProcessingJobRepository jobRepository;
    private final DocumentRepository documentRepository;
    private final DocumentProperties properties;
    private AnalyticsEventService analyticsEventService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAnalyticsEventService(AnalyticsEventService analyticsEventService) {
        this.analyticsEventService = analyticsEventService;
    }

    public DocumentProcessingJobService(
            DocumentProcessingJobRepository jobRepository,
            DocumentRepository documentRepository,
            DocumentProperties properties
    ) {
        this.jobRepository = jobRepository;
        this.documentRepository = documentRepository;
        this.properties = properties;
    }

    @Transactional
    public DocumentProcessingJob enqueueJob(Document document) {
        if (jobRepository.existsByDocumentIdAndStatusIn(
                document.getId(), List.of(JobStatus.PENDING, JobStatus.PROCESSING))) {
            throw new BusinessException("A processing job is already active for this document");
        }
        DocumentProcessingJob job = new DocumentProcessingJob(document, properties.processing().maxRetries());
        return jobRepository.save(job);
    }

    @Transactional(readOnly = true)
    public List<UUID> findReadyJobIds(int batchSize) {
        return jobRepository.findReadyJobIds(
                JobStatus.PENDING,
                Instant.now(),
                PageRequest.of(0, batchSize)
        );
    }

    @Transactional
    public Optional<ClaimedJob> claimJobForProcessing(UUID jobId) {
        Optional<DocumentProcessingJob> optJob = jobRepository.findById(jobId);
        if (optJob.isEmpty()) {
            return Optional.empty();
        }
        DocumentProcessingJob job = optJob.get();
        if (job.getStatus() != JobStatus.PENDING || job.getNextRunAt().isAfter(Instant.now())) {
            return Optional.empty();
        }

        Document document = job.getDocument();
        job.markProcessing(Instant.now());
        document.markProcessing();

        jobRepository.save(job);
        documentRepository.save(document);

        return Optional.of(new ClaimedJob(
                job.getId(),
                document.getId(),
                document.getKnowledgeBase().getId(),
                document.getOriginalFilename(),
                document.getStorageKey(),
                document.getFileExtension(),
                document.getContentType()
        ));
    }

    @Transactional
    public void handleFailure(UUID jobId, String errorMessage) {
        jobRepository.findById(jobId).ifPresent(job -> {
            String safeError = truncateError(errorMessage);
            Document document = job.getDocument();
            if (job.hasRemainingAttempts()) {
                long delayMs = properties.processing().retryBackoffMs() * (1L << Math.max(0, job.getAttempts() - 1));
                job.scheduleRetry(safeError, Instant.now().plusMillis(delayMs));
                document.markUploadedForRetry();
            } else {
                job.markFailed(safeError);
                document.markFailed(safeError);
                if (analyticsEventService != null) {
                    analyticsEventService.record(
                            document.getKnowledgeBase().getOrganization() != null
                                    ? document.getKnowledgeBase().getOrganization().getId()
                                    : null,
                            document.getKnowledgeBase().getWorkspace() != null
                                    ? document.getKnowledgeBase().getWorkspace().getId()
                                    : null,
                            document.getKnowledgeBase().getId(),
                            document.getUploadedBy().getId(),
                            AnalyticsEventType.DOCUMENT_PROCESSING_FAILED,
                            AnalyticsEventStatus.FAILED,
                            null,
                            null,
                            "doc-failed-" + document.getId() + "-" + job.getAttempts(),
                            null
                    );
                }
            }
            jobRepository.save(job);
            documentRepository.save(document);
        });
    }

    @Transactional
    public DocumentProcessingJob resetForManualRetry(Document document) {
        if (jobRepository.existsByDocumentIdAndStatusIn(
                document.getId(), List.of(JobStatus.PENDING, JobStatus.PROCESSING))) {
            throw new BusinessException("Document already has an active processing job");
        }
        DocumentProcessingJob job = jobRepository.findByDocumentId(document.getId())
                .orElseGet(() -> new DocumentProcessingJob(document, properties.processing().maxRetries()));
        job.resetForManualRetry(properties.processing().maxRetries());
        document.markUploadedForRetry();
        documentRepository.save(document);
        return jobRepository.save(job);
    }

    @Transactional
    public int recoverAbandonedJobs() {
        Instant now = Instant.now();
        Instant staleBefore = now.minusMillis(properties.processing().jobTimeoutMs());
        return jobRepository.recoverStaleProcessingJobs(
                JobStatus.PROCESSING, JobStatus.PENDING, staleBefore, now
        );
    }

    private static String truncateError(String error) {
        if (error == null || error.isBlank()) {
            return "Document processing failed";
        }
        return error.length() > 1000 ? error.substring(0, 1000) : error;
    }

    public record ClaimedJob(
            UUID jobId,
            UUID documentId,
            UUID knowledgeBaseId,
            String originalFilename,
            String storageKey,
            String fileExtension,
            String contentType
    ) {
    }
}
