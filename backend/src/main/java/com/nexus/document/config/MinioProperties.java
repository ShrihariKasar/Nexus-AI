package com.nexus.document.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nexus.storage.minio")
public record MinioProperties(
        String endpoint,
        String accessKey,
        String secretKey,
        String bucket,
        String region,
        long connectTimeoutMs,
        long readTimeoutMs,
        long writeTimeoutMs
) {
    public MinioProperties {
        if (endpoint == null || endpoint.isBlank()) endpoint = "http://localhost:9000";
        if (bucket == null || bucket.isBlank()) bucket = "nexus-documents";
        if (region == null || region.isBlank()) region = "us-east-1";
        if (connectTimeoutMs <= 0) connectTimeoutMs = 5000;
        if (readTimeoutMs <= 0) readTimeoutMs = 30000;
        if (writeTimeoutMs <= 0) writeTimeoutMs = 30000;
    }

    public boolean hasCredentials() {
        return accessKey != null && !accessKey.isBlank()
                && secretKey != null && !secretKey.isBlank();
    }
}
