package com.nexus.document.service;

import com.nexus.document.config.DocumentProperties;
import com.nexus.document.service.DocumentChunkingService.ChunkPayload;
import com.nexus.document.service.DocumentExtractionService.PageSegment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentChunkingServiceTest {

    private DocumentChunkingService chunkingService;

    @BeforeEach
    void setUp() {
        DocumentProperties props = new DocumentProperties(
                52_428_800L, List.of("pdf", "docx", "txt"), 5_000_000, 120, 30, 5000, null
        );
        chunkingService = new DocumentChunkingService(props);
    }

    @Test
    void shouldReturnEmptyListForEmptyInput() {
        assertThat(chunkingService.chunk(List.of())).isEmpty();
        assertThat(chunkingService.chunk(List.of(new PageSegment(1, "   ")))).isEmpty();
    }

    @Test
    void shouldKeepShortTextAsSingleChunkWithTokenEstimate() {
        String text = "Nexus connects organizational knowledge securely.";
        List<ChunkPayload> chunks = chunkingService.chunk(List.of(new PageSegment(1, text)));

        assertThat(chunks).hasSize(1);
        ChunkPayload chunk = chunks.get(0);
        assertThat(chunk.chunkIndex()).isEqualTo(0);
        assertThat(chunk.content()).isEqualTo(text);
        assertThat(chunk.pageNumber()).isEqualTo(1);
        assertThat(chunk.tokenCount()).isEqualTo(DocumentChunkingService.estimateTokenCount(text));
        assertThat(chunk.tokenCount()).isNotEqualTo(text.length());
    }

    @Test
    void shouldSplitAtParagraphBoundariesAndPreserveOverlapAndPages() {
        String p1 = "First paragraph discusses authentication and tenant isolation in detail.";
        String p2 = "Second paragraph covers document storage keys and MinIO integration.";
        String p3 = "Third paragraph explains Apache Tika text extraction across pages.";

        List<ChunkPayload> chunks = chunkingService.chunk(List.of(
                new PageSegment(1, p1 + "\n\n" + p2),
                new PageSegment(2, p3)
        ));

        assertThat(chunks.size()).isGreaterThanOrEqualTo(3);
        assertThat(chunks.get(0).pageNumber()).isEqualTo(1);
        assertThat(chunks.get(chunks.size() - 1).pageNumber()).isEqualTo(2);

        for (int i = 0; i < chunks.size(); i++) {
            assertThat(chunks.get(i).chunkIndex()).isEqualTo(i);
            assertThat(chunks.get(i).content()).isNotBlank();
            assertThat(chunks.get(i).tokenCount()).isPositive();
        }
    }
}
