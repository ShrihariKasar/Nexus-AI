package com.nexus.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.rag")
public record RagProperties(
        int topK,
        double similarityThreshold,
        int historyLimit
) {
    public RagProperties {
        if (topK <= 0 || topK > 50) {
            topK = 5;
        }
        if (similarityThreshold < 0.0d || similarityThreshold > 1.0d) {
            similarityThreshold = 0.35d;
        }
        if (historyLimit < 0 || historyLimit > 50) {
            historyLimit = 10;
        }
    }
}
