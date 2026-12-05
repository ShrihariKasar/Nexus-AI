package com.nexus.document.dto;

import com.nexus.document.entity.DocumentStatus;

import java.io.InputStream;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class DocumentDto {

    private DocumentDto() {
    }

    public record Response(
            UUID id,
            String fileName,
            String originalFilename,
            String fileType,
            String fileExtension,
            String contentType,
            long fileSize,
            String checksum,
            DocumentStatus status,
            int chunkCount,
            int totalChunks,
            Integer totalPages,
            String errorMessage,
            UUID knowledgeBaseId,
            Instant createdAt,
            Instant updatedAt,
            Instant processedAt
    ) {
    }

    public record StatusResponse(
            UUID documentId,
            DocumentStatus status,
            int chunkCount,
            int retryCount,
            String failureReason,
            Instant createdAt,
            Instant updatedAt,
            Instant processedAt
    ) {
    }

    public record ChunkResponse(
            UUID id,
            int chunkIndex,
            String content,
            Integer tokenCount,
            Integer pageNumber,
            Map<String, Object> metadata,
            Instant createdAt
    ) {
    }

    public record DownloadPayload(
            String filename,
            String contentType,
            long fileSize,
            InputStream contentStream
    ) {
    }
}
