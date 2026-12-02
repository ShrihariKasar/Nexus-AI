package com.nexus.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class BillingDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PlanResponse {
        private UUID id;
        private String code;
        private String name;
        private String description;
        private BigDecimal priceMonthly;
        private int maxWorkspaces;
        private int maxDocuments;
        private long maxStorageBytes;
        private int maxAiQueriesPerMonth;
        private List<String> features;
        private boolean active;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SubscriptionResponse {
        private UUID id;
        private String status;
        private PlanResponse plan;
        private Instant currentPeriodStart;
        private Instant currentPeriodEnd;
        private boolean cancelAtPeriodEnd;
        private long currentStorageBytes;
        private long currentMonthQueries;
    }
}
