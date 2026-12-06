package com.nexus.document.storage;

import com.nexus.common.exception.ErrorCode;
import com.nexus.common.exception.NexusException;
import com.nexus.document.config.MinioProperties;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.util.Locale;
import java.util.UUID;

/**
 * S3-compatible object storage service backed by MinIO for uploaded document binaries.
 */
@Service
public class DocumentStorageService {

    private static final Logger log = LoggerFactory.getLogger(DocumentStorageService.class);

    private final ObjectProvider<MinioClient> minioClientProvider;
    private final MinioProperties properties;

    public DocumentStorageService(ObjectProvider<MinioClient> minioClientProvider, MinioProperties properties) {
        this.minioClientProvider = minioClientProvider;
        this.properties = properties;
    }

    /**
     * Generates a unique object key scoped to the given knowledge base.
     */
    public String generateStorageKey(UUID knowledgeBaseId, String extension) {
        if (knowledgeBaseId == null) {
            throw new IllegalArgumentException("knowledgeBaseId must not be null");
        }
        String normalizedExt = extension == null ? "" : extension.trim().toLowerCase(Locale.ROOT);
        if (normalizedExt.startsWith(".")) {
            normalizedExt = normalizedExt.substring(1);
        }
        String suffix = normalizedExt.isEmpty() ? "" : "." + normalizedExt;
        return "kb/" + knowledgeBaseId + "/" + UUID.randomUUID() + suffix;
    }

    /**
     * Uploads a document stream to MinIO, creating the configured bucket if needed.
     */
    public void upload(String storageKey, InputStream content, long sizeBytes, String contentType) {
        MinioClient client = requireClient();
        String bucket = properties.bucket();
        try {
            ensureBucketExists(client, bucket);
            PutObjectArgs.Builder builder = PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(storageKey)
                    .stream(content, sizeBytes, -1);
            if (contentType != null && !contentType.isBlank()) {
                builder.contentType(contentType);
            }
            client.putObject(builder.build());
        } catch (Exception ex) {
            throw new StorageException("Failed to upload object to storage: " + storageKey, ex);
        }
    }

    /**
     * Downloads a document stream from MinIO. Caller is responsible for closing the returned stream.
     */
    public InputStream download(String storageKey) {
        MinioClient client = requireClient();
        try {
            return client.getObject(
                    GetObjectArgs.builder()
                            .bucket(properties.bucket())
                            .object(storageKey)
                            .build()
            );
        } catch (Exception ex) {
            throw new StorageException("Failed to download object from storage: " + storageKey, ex);
        }
    }

    /**
     * Deletes a document object from MinIO.
     */
    public void delete(String storageKey) {
        MinioClient client = requireClient();
        try {
            client.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(properties.bucket())
                            .object(storageKey)
                            .build()
            );
        } catch (Exception ex) {
            log.warn("Failed to delete object {} from bucket {}: {}", storageKey, properties.bucket(), ex.getMessage());
            throw new StorageException("Failed to delete object from storage: " + storageKey, ex);
        }
    }

    private void ensureBucketExists(MinioClient client, String bucket) throws Exception {
        boolean exists = client.bucketExists(BucketExistsArgs.builder().bucket(bucket).build());
        if (!exists) {
            client.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            log.info("Created MinIO bucket {}", bucket);
        }
    }

    private MinioClient requireClient() {
        MinioClient client = minioClientProvider.getIfAvailable();
        if (client == null) {
            throw new StorageException("MinIO object storage is not configured (missing access-key or secret-key)");
        }
        return client;
    }

    public static class StorageException extends NexusException {
        public StorageException(String message) {
            super(ErrorCode.SERVICE_UNAVAILABLE, message);
        }

        public StorageException(String message, Throwable cause) {
            super(ErrorCode.SERVICE_UNAVAILABLE, message, cause);
        }
    }
}
