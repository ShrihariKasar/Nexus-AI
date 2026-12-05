package com.nexus.embedding.service;

import com.nexus.document.entity.Document;
import com.nexus.document.entity.DocumentChunk;
import com.nexus.document.entity.DocumentStatus;
import com.nexus.document.repository.DocumentChunkRepository;
import com.nexus.document.repository.DocumentRepository;
import com.nexus.embedding.exception.QuotaExceededException;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmbeddingIndexingServiceTest {

    @Mock
    private EmbeddingService embeddingService;
    @Mock
    private VectorStoreService vectorStoreService;
    @Mock
    private DocumentRepository documentRepository;
    @Mock
    private DocumentChunkRepository chunkRepository;
    @Mock
    private TransactionTemplate transactionTemplate;

    private EmbeddingIndexingService indexingService;
    private Document document;
    private DocumentChunk chunk1;
    private DocumentChunk chunk2;

    @BeforeEach
    void setUp() {
        indexingService = new EmbeddingIndexingService(
                embeddingService, vectorStoreService, documentRepository, chunkRepository, transactionTemplate
        );

        User user = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        KnowledgeBase kb = new KnowledgeBase(null, null, "KB", null, user);
        ReflectionTestUtils.setField(kb, "id", UUID.randomUUID());
        document = new Document(kb, user, "doc.txt", "kb/doc.txt", "text/plain", "txt", 50L, "sum");
        ReflectionTestUtils.setField(document, "id", UUID.randomUUID());
        document.markProcessed(2, 1);

        chunk1 = new DocumentChunk(document, 0, "First chunk content", 4, 1, Map.of());
        ReflectionTestUtils.setField(chunk1, "id", UUID.randomUUID());
        chunk2 = new DocumentChunk(document, 1, "Second chunk content", 4, 1, Map.of());
        ReflectionTestUtils.setField(chunk2, "id", UUID.randomUUID());

        lenient().when(embeddingService.getModelName()).thenReturn("gemini-embedding-001");
        lenient().when(transactionTemplate.execute(any())).thenAnswer(inv -> {
            TransactionCallback<?> cb = inv.getArgument(0);
            return cb.doInTransaction(null);
        });
        lenient().doAnswer(inv -> {
            Consumer<TransactionStatus> action = inv.getArgument(0);
            action.accept(null);
            return null;
        }).when(transactionTemplate).executeWithoutResult(any());
    }

    @Test
    void indexDocumentPersistsEmbeddingsAndMarksDocumentIndexed() {
        when(documentRepository.findByIdWithKnowledgeBaseAndUser(document.getId())).thenReturn(Optional.of(document));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(document.getId())).thenReturn(List.of(chunk1, chunk2));
        when(vectorStoreService.findEmbeddedChunkIdsByDocumentId(document.getId(), "gemini-embedding-001"))
                .thenReturn(Set.of());
        when(embeddingService.embedDocuments(List.of("First chunk content", "Second chunk content")))
                .thenReturn(List.of(new float[]{0.1f, 0.2f}, new float[]{0.3f, 0.4f}));

        EmbeddingIndexingService.IndexingResult result = indexingService.indexDocument(document.getId(), false);

        assertThat(result.markedIndexed()).isTrue();
        assertThat(result.newlyEmbeddedChunks()).isEqualTo(2);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.INDEXED);
        verify(vectorStoreService).upsertChunkEmbeddings(
                eq(document.getId()), eq(document.getKnowledgeBase().getId()), eq("gemini-embedding-001"), any()
        );
    }

    @Test
    void indexDocumentSkipsAlreadyEmbeddedChunksToAvoidDuplicateIndexing() {
        when(documentRepository.findByIdWithKnowledgeBaseAndUser(document.getId())).thenReturn(Optional.of(document));
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));
        when(chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(document.getId())).thenReturn(List.of(chunk1, chunk2));
        when(vectorStoreService.findEmbeddedChunkIdsByDocumentId(document.getId(), "gemini-embedding-001"))
                .thenReturn(Set.of(chunk1.getId(), chunk2.getId()));

        EmbeddingIndexingService.IndexingResult result = indexingService.indexDocument(document.getId(), false);

        assertThat(result.newlyEmbeddedChunks()).isZero();
        assertThat(result.markedIndexed()).isTrue();
        verify(embeddingService, never()).embedDocuments(any());
        verify(vectorStoreService, never()).upsertChunkEmbeddings(any(), any(), any(), any());
    }

    @Test
    void quotaExceededKeepsDocumentInProcessedStatus() {
        when(documentRepository.findByIdWithKnowledgeBaseAndUser(document.getId())).thenReturn(Optional.of(document));
        when(chunkRepository.findAllByDocumentIdOrderByChunkIndexAsc(document.getId())).thenReturn(List.of(chunk1));
        when(vectorStoreService.findEmbeddedChunkIdsByDocumentId(document.getId(), "gemini-embedding-001"))
                .thenReturn(Set.of());
        when(embeddingService.embedDocuments(any())).thenThrow(new QuotaExceededException("Quota exceeded"));

        assertThatThrownBy(() -> indexingService.indexDocument(document.getId(), false))
                .isInstanceOf(QuotaExceededException.class);
        assertThat(document.getStatus()).isEqualTo(DocumentStatus.PROCESSED);
    }
}
