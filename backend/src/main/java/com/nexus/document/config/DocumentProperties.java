package com.nexus.document.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "nexus.documents")
public record DocumentProperties(
        long maxUploadSizeBytes,
        List<String> allowedExtensions,
        int maxExtractedChars,
        int chunkSize,
        int chunkOverlap,
        int maxChunksPerDocument,
        ProcessingProperties processing
) {
    public DocumentProperties {
        if (maxUploadSizeBytes <= 0) maxUploadSizeBytes = 52_428_800L;
        if (allowedExtensions == null || allowedExtensions.isEmpty()) {
            allowedExtensions = List.of("pdf", "docx", "txt");
        }
        if (maxExtractedChars <= 0) maxExtractedChars = 5_000_000;
        if (chunkSize <= 0) chunkSize = 1000;
        if (chunkOverlap < 0 || chunkOverlap >= chunkSize) chunkOverlap = Math.min(200, chunkSize / 5);
        if (maxChunksPerDocument <= 0) maxChunksPerDocument = 5000;
        if (processing == null) {
            processing = new ProcessingProperties(10, 3000, 3, 5000, 300_000);
        }
    }

    public record ProcessingProperties(
            int batchSize,
            long pollIntervalMs,
            int maxRetries,
            long retryBackoffMs,
            long jobTimeoutMs
    ) {
        public ProcessingProperties {
            if (batchSize <= 0) batchSize = 10;
            if (pollIntervalMs <= 0) pollIntervalMs = 3000;
            if (maxRetries <= 0) maxRetries = 3;
            if (retryBackoffMs <= 0) retryBackoffMs = 5000;
            if (jobTimeoutMs <= 0) jobTimeoutMs = 300_000;
        }
    }
}
