package com.nexus.document.worker;

import com.nexus.document.config.DocumentProperties;
import com.nexus.document.service.DocumentProcessingJobService;
import com.nexus.document.service.DocumentProcessingService;
import com.nexus.embedding.service.EmbeddingIndexingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class DocumentProcessingWorker {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingWorker.class);

    private final DocumentProcessingJobService jobService;
    private final DocumentProcessingService processingService;
    private final EmbeddingIndexingService embeddingIndexingService;
    private final DocumentProperties properties;

    public DocumentProcessingWorker(
            DocumentProcessingJobService jobService,
            DocumentProcessingService processingService,
            EmbeddingIndexingService embeddingIndexingService,
            DocumentProperties properties
    ) {
        this.jobService = jobService;
        this.processingService = processingService;
        this.embeddingIndexingService = embeddingIndexingService;
        this.properties = properties;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void recoverStaleJobsOnStartup() {
        int recovered = jobService.recoverAbandonedJobs();
        if (recovered > 0) {
            log.info("Recovered {} abandoned document processing jobs on startup", recovered);
        }
    }

    @Scheduled(fixedDelayString = "${nexus.documents.processing.poll-interval-ms:3000}")
    public void pollAndProcessPendingJobs() {
        jobService.recoverAbandonedJobs();
        List<UUID> readyJobIds = jobService.findReadyJobIds(properties.processing().batchSize());
        for (UUID jobId : readyJobIds) {
            processingService.processJob(jobId);
        }
        embeddingIndexingService.indexPendingProcessedDocuments(properties.processing().batchSize());
    }
}
