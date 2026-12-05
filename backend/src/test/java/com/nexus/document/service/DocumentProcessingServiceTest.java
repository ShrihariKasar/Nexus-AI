package com.nexus.document.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.document.config.DocumentProperties;
import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentProcessingJob;
import com.nexus.document.entity.DocumentStatus;
import com.nexus.document.entity.JobStatus;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentProcessingJobRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.document.service.DocumentChunkingService.ChunkPayload;
import com.nexus.document.service.DocumentExtractionService.ExtractedDocument;
import com.nexus.document.service.DocumentExtractionService.PageSegment;
import com.nexus.document.storage.DocumentStorageService;
import com.nexus.embedding.service.EmbeddingIndexingService;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentProcessingServiceTest {

    @Mock
    private DocumentProcessingJobRepository jobRepository;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentChunkRepository chunkRepository;
    @Mock
    private DocumentStorageService storageService;
    @Mock
    private DocumentExtractionService extractionService;
    @Mock
    private DocumentChunkingService chunkingService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private EmbeddingIndexingService embeddingIndexingService;

    private DocumentProcessingJobService jobService;
    private DocumentProcessingService processingService;

    private Document document;
    private DocumentProcessingJob job;

    @BeforeEach
    void setUp() {
        DocumentProperties props = new DocumentProperties(
                52_428_800L, List.of("pdf", "docx", "txt"), 5_000_000, 1000, 200, 5000,
                new DocumentProperties.ProcessingProperties(10, 3000, 3, 1000, 60_000)
        );
        jobService = new DocumentProcessingJobService(jobRepository, documentRepository, props);
        processingService = new DocumentProcessingService(
                jobService, storageService, extractionService, chunkingService,
                documentRepository, chunkRepository, jobRepository, transactionTemplate,
                embeddingIndexingService
        );

        User user = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        KnowledgeBase kb = new KnowledgeBase(null, null, "KB", null, user);
        ReflectionTestUtils.setField(kb, "id", UUID.randomUUID());
        document = new Document(kb, user, "guide.txt", "kb/1/guide.txt", "text/plain", "txt", 100L, "abc");
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        job = new DocumentProcessingJob(document, 3);
        ReflectionTestUtils.setField(job, "id", UUID.randomUUID());
    }

    @Test
    void shouldProcessJobAndMarkDocumentProcessed() {
        when(jobRepository.findById(job.getId())).thenReturn(Optional.of(job));
        when(storageService.download("kb/1/guide.txt"))
                .thenReturn(new ByteArrayInputStream("Sample text".getBytes(StandardCharsets.UTF_8)));
        when(extractionService.extract(any(), eq("txt"), eq("guide.txt")))
                .thenReturn(new ExtractedDocument(List.of(new PageSegment(1, "Sample text")), 1, Map.of()));
        when(chunkingService.chunk(any()))
                .thenReturn(List.of(new ChunkPayload(0, "Sample text", 3, 1)));
        doAnswer(inv -> {
            @SuppressWarnings("unchecked")
            Consumer<TransactionStatus> action = inv.getArgument(0);
            action.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));

        processingService.processJob(job.getId());

        assertThat(document.getStatus()).isEqualTo(DocumentStatus.PROCESSED);
        assertThat(document.getTotalChunks()).isEqualTo(1);
        assertThat(job.getStatus()).isEqualTo(JobStatus.COMPLETED);
        verify(chunkRepository).saveAll(any());
    }

    @Test
    void shouldScheduleRetryThenFailWhenMaxAttemptsReached() {
        when(jobRepository.findById(job.getId())).thenReturn(Optional.of(job));
        when(storageService.download("kb/1/guide.txt")).thenThrow(new RuntimeException("MinIO timeout"));

        processingService.processJob(job.getId());
        assertThat(job.getStatus()).isEqualTo(JobStatus.PENDING);
        assertThat(job.getAttempts()).isEqualTo(1);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.UPLOADED);

        // Exhaust remaining attempts
        ReflectionTestUtils.setField(job, "attempts", 2);
        ReflectionTestUtils.setField(job, "nextRunAt", Instant.now().minusSeconds(1));
        processingService.processJob(job.getId());

        assertThat(job.getStatus()).isEqualTo(JobStatus.FAILED);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.FAILED);
        assertThat(document.getErrorMessage()).contains("MinIO timeout");
    }

    @Test
    void shouldPreventDuplicateActiveJobsAndSupportRestartRecovery() {
        when(jobRepository.existsByDocumentIdAndStatusIn(eq(document.getId()), any())).thenReturn(true);

        assertThatThrownBy(() -> jobService.enqueueJob(document))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already active");

        when(jobRepository.recoverStaleProcessingJobs(eq(JobStatus.PROCESSING), eq(JobStatus.PENDING), any(), any()))
                .thenReturn(2);
        assertThat(jobService.recoverAbandonedJobs()).isEqualTo(2);
    }
}
