package com.nexus.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

public class DocumentDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Response {
        private UUID id;
        private UUID knowledgeBaseId;
        private String knowledgeBaseName;
        private UUID workspaceId;
        private String title;
        private String originalFilename;
        private String fileType;
        private long fileSizeBytes;
        private String processingStatus;
        private String errorMessage;
        private int totalPages;
        private int totalChunks;
        private UUID uploadedById;
        private String uploadedByName;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChunkResponse {
        private UUID id;
        private UUID documentId;
        private int chunkIndex;
        private String content;
        private Integer pageNumber;
        private String sectionTitle;
        private int tokenCount;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UploadResponse {
        private UUID documentId;
        private String title;
        private String processingStatus;
        private String message;
    }
}
