package com.nexus.document.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "document_processing_jobs")
public class DocumentProcessingJob {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "document_id", nullable = false, unique = true)
    private Document document;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private JobStatus status = JobStatus.PENDING;

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Column(name = "max_attempts", nullable = false)
    private int maxAttempts = 3;

    @Column(name = "last_error", columnDefinition = "TEXT")
    private String lastError;

    @Column(name = "locked_at")
    private Instant lockedAt;

    @Column(name = "next_run_at", nullable = false)
    private Instant nextRunAt = Instant.now();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DocumentProcessingJob() {
    }

    public DocumentProcessingJob(Document document, int maxAttempts) {
        this.document = document;
        this.maxAttempts = maxAttempts;
        this.status = JobStatus.PENDING;
        this.attempts = 0;
        this.nextRunAt = Instant.now();
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.nextRunAt == null) {
            this.nextRunAt = now;
        }
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Document getDocument() {
        return document;
    }

    public JobStatus getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public String getLastError() {
        return lastError;
    }

    public Instant getLockedAt() {
        return lockedAt;
    }

    public Instant getNextRunAt() {
        return nextRunAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void markProcessing(Instant now) {
        this.status = JobStatus.PROCESSING;
        this.attempts++;
        this.lockedAt = now;
        this.lastError = null;
    }

    public void markCompleted() {
        this.status = JobStatus.COMPLETED;
        this.lockedAt = null;
        this.lastError = null;
    }

    public void scheduleRetry(String error, Instant nextRunAt) {
        this.status = JobStatus.PENDING;
        this.lockedAt = null;
        this.lastError = error;
        this.nextRunAt = nextRunAt;
    }

    public void markFailed(String error) {
        this.status = JobStatus.FAILED;
        this.lockedAt = null;
        this.lastError = error;
    }

    public void resetForManualRetry(int maxAttempts) {
        this.status = JobStatus.PENDING;
        this.attempts = 0;
        this.maxAttempts = maxAttempts;
        this.lockedAt = null;
        this.lastError = null;
        this.nextRunAt = Instant.now();
    }

    public boolean hasRemainingAttempts() {
        return attempts < maxAttempts;
    }
}
