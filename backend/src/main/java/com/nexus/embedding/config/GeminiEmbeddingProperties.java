package com.nexus.embedding.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.ai.gemini")
public record GeminiEmbeddingProperties(
        String apiKey,
        String baseUrl,
        String embeddingModel,
        int embeddingDimension,
        int batchSize,
        int connectTimeoutMs,
        int readTimeoutMs
) {
    public GeminiEmbeddingProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "https://generativelanguage.googleapis.com/v1beta";
        }
        if (embeddingModel == null || embeddingModel.isBlank()) {
            embeddingModel = "gemini-embedding-001";
        }
        if (embeddingDimension <= 0) {
            embeddingDimension = 768;
        }
        if (batchSize <= 0 || batchSize > 100) {
            batchSize = 50;
        }
        if (connectTimeoutMs <= 0) {
            connectTimeoutMs = 10000;
        }
        if (readTimeoutMs <= 0) {
            readTimeoutMs = 30000;
        }
    }
}
