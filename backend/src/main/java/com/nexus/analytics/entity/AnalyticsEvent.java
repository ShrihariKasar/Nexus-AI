package com.nexus.analytics.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "analytics_events")
public class AnalyticsEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "organization_id")
    private UUID organizationId;

    @Column(name = "workspace_id")
    private UUID workspaceId;

    @Column(name = "knowledge_base_id")
    private UUID knowledgeBaseId;

    @Column(name = "user_id")
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 64)
    private AnalyticsEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 32)
    private AnalyticsEventStatus status = AnalyticsEventStatus.SUCCESS;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "result_count")
    private Integer resultCount;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "metadata", columnDefinition = "jsonb")
    private Map<String, Object> metadata;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AnalyticsEvent() {
    }

    public AnalyticsEvent(
            UUID organizationId,
            UUID workspaceId,
            UUID knowledgeBaseId,
            UUID userId,
            AnalyticsEventType eventType,
            AnalyticsEventStatus status,
            Long durationMs,
            Integer resultCount,
            String correlationId,
            Map<String, Object> metadata
    ) {
        this.organizationId = organizationId;
        this.workspaceId = workspaceId;
        this.knowledgeBaseId = knowledgeBaseId;
        this.userId = userId;
        this.eventType = eventType;
        this.status = status != null ? status : AnalyticsEventStatus.SUCCESS;
        this.durationMs = durationMs;
        this.resultCount = resultCount;
        this.correlationId = correlationId;
        this.metadata = metadata;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() {
        return organizationId;
    }

    public UUID getWorkspaceId() {
        return workspaceId;
    }

    public UUID getKnowledgeBaseId() {
        return knowledgeBaseId;
    }

    public UUID getUserId() {
        return userId;
    }

    public AnalyticsEventType getEventType() {
        return eventType;
    }

    public AnalyticsEventStatus getStatus() {
        return status;
    }

    public Long getDurationMs() {
        return durationMs;
    }

    public Integer getResultCount() {
        return resultCount;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
