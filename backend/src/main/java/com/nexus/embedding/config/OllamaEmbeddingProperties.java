package com.nexus.embedding.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.ai.ollama")
public record OllamaEmbeddingProperties(
        String baseUrl,
        String embeddingModel,
        int embeddingDimension,
        int batchSize,
        int connectTimeoutMs,
        int readTimeoutMs
) {
    public OllamaEmbeddingProperties {
        if (baseUrl == null || baseUrl.isBlank()) {
            baseUrl = "http://localhost:11434";
        }
        if (embeddingModel == null || embeddingModel.isBlank()) {
            embeddingModel = "nomic-embed-text";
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
            readTimeoutMs = 60000;
        }
    }
}
