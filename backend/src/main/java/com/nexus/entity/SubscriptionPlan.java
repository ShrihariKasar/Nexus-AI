package com.nexus.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscription_plans")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubscriptionPlan {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, unique = true, length = 50)
    private String code; // FREE, PRO, ENTERPRISE

    @Column(nullable = false, length = 100)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "price_monthly", nullable = false, precision = 10, scale = 2)
    @Builder.Default
    private BigDecimal priceMonthly = BigDecimal.ZERO;

    @Column(name = "max_workspaces", nullable = false)
    @Builder.Default
    private int maxWorkspaces = 1;

    @Column(name = "max_documents", nullable = false)
    @Builder.Default
    private int maxDocuments = 10;

    @Column(name = "max_storage_bytes", nullable = false)
    @Builder.Default
    private long maxStorageBytes = 52428800L; // 50MB

    @Column(name = "max_ai_queries_per_month", nullable = false)
    @Builder.Default
    private int maxAiQueriesPerMonth = 100;

    @Column(name = "features_json", columnDefinition = "TEXT")
    private String featuresJson;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
