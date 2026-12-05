package com.nexus.document.entity;

import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "knowledge_base_id", nullable = false)
    private KnowledgeBase knowledgeBase;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "uploaded_by", nullable = false)
    private User uploadedBy;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "original_filename", nullable = false, length = 500)
    private String originalFilename;

    @Column(name = "storage_key", nullable = false, length = 1000)
    private String storageKey;

    @Column(name = "content_type", length = 255)
    private String contentType;

    @Column(name = "file_type", nullable = false, length = 64)
    private String fileType;

    @Column(name = "file_extension", length = 20)
    private String fileExtension;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Column(name = "checksum", length = 128)
    private String checksum;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private DocumentStatus status = DocumentStatus.UPLOADING;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount = 0;

    @Column(name = "total_chunks", nullable = false)
    private int totalChunks = 0;

    @Column(name = "total_pages")
    private Integer totalPages;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "processed_at")
    private Instant processedAt;

    protected Document() {
    }

    public Document(
            KnowledgeBase knowledgeBase,
            User uploadedBy,
            String originalFilename,
            String storageKey,
            String contentType,
            String fileExtension,
            long fileSize,
            String checksum
    ) {
        this.knowledgeBase = knowledgeBase;
        this.uploadedBy = uploadedBy;
        this.originalFilename = originalFilename;
        this.fileName = originalFilename.length() > 255 ? originalFilename.substring(0, 255) : originalFilename;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.fileExtension = fileExtension.toLowerCase(Locale.ROOT);
        this.fileType = fileExtension.toUpperCase(Locale.ROOT);
        this.fileSize = fileSize;
        this.checksum = checksum;
        this.status = DocumentStatus.UPLOADED;
        this.chunkCount = 0;
        this.totalChunks = 0;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public KnowledgeBase getKnowledgeBase() {
        return knowledgeBase;
    }

    public User getUploadedBy() {
        return uploadedBy;
    }

    public String getFileName() {
        return fileName;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public String getFileType() {
        return fileType;
    }

    public String getFileExtension() {
        return fileExtension;
    }

    public long getFileSize() {
        return fileSize;
    }

    public String getChecksum() {
        return checksum;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public int getTotalChunks() {
        return totalChunks;
    }

    public Integer getTotalPages() {
        return totalPages;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getProcessedAt() {
        return processedAt;
    }

    public void markProcessing() {
        this.status = DocumentStatus.PROCESSING;
        this.errorMessage = null;
    }

    public void markProcessed(int totalChunks, Integer totalPages) {
        this.status = DocumentStatus.PROCESSED;
        this.chunkCount = totalChunks;
        this.totalChunks = totalChunks;
        this.totalPages = totalPages;
        this.errorMessage = null;
        this.processedAt = Instant.now();
    }

    public void markIndexed() {
        this.status = DocumentStatus.INDEXED;
        this.errorMessage = null;
    }

    public void markFailed(String errorMessage) {
        this.status = DocumentStatus.FAILED;
        this.errorMessage = errorMessage;
    }

    public void markUploadedForRetry() {
        this.status = DocumentStatus.UPLOADED;
        this.errorMessage = null;
    }
}
