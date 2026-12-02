package com.nexus.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

public class AnalyticsDto {

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class OverviewResponse {
        private long totalDocuments;
        private long totalKnowledgeBases;
        private long totalConversations;
        private long totalAiQueries;
        private long totalTokensConsumed;
        private long storageUsedBytes;
        private long storageLimitBytes;
        private int monthlyQueryLimit;
        private long monthlyQueryUsed;
        private List<ActivityPoint> queryActivity;
        private List<StatusCount> documentStatusCounts;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityPoint {
        private String date;
        private long queryCount;
        private long tokensConsumed;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class StatusCount {
        private String status;
        private long count;
    }
}
