package com.nexus.analytics.dto;

import com.nexus.common.response.PagedResponse;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class AnalyticsDto {

    private AnalyticsDto() {
    }

    public record RecentDocument(
            UUID id,
            String fileName,
            String status,
            Instant createdAt
    ) {
    }

    public record RecentConversation(
            UUID id,
            String title,
            Instant updatedAt
    ) {
    }

    public record DashboardStats(
            long totalDocuments,
            long totalKnowledgeBases,
            long totalQueries,
            long storageUsedBytes,
            List<RecentDocument> recentDocuments,
            List<RecentConversation> recentConversations
    ) {
    }

    public record OverviewResponse(
            long totalDocuments,
            long indexedDocuments,
            long processingDocuments,
            long failedDocuments,
            long totalKnowledgeBases,
            long totalConversations,
            long totalChatMessages,
            long totalSearches,
            long totalStorageUsedBytes,
            long activeMembers,
            List<RecentDocument> recentDocuments,
            List<RecentConversation> recentConversations
    ) {
    }

    public record QueryVolumePoint(String date, long count) {
    }

    public record DocumentProcessingPoint(String date, long indexed, long failed) {
    }

    public record StorageGrowthPoint(String date, long bytes) {
    }

    public record AnalyticsData(
            List<QueryVolumePoint> queryVolume,
            List<DocumentProcessingPoint> documentProcessing,
            List<StorageGrowthPoint> storageGrowth
    ) {
    }

    public record NamedCount(String name, long count) {
    }

    public record TimeSeriesPoint(String date, long count) {
    }

    public record AiUsageSeriesPoint(String date, long chatCount, long searchCount, long failedCount) {
    }

    public record DocumentActivityItem(
            UUID id,
            String fileName,
            String fileType,
            long fileSize,
            String status,
            String knowledgeBaseName,
            Instant createdAt
    ) {
    }

    public record DocumentAnalyticsResponse(
            long totalUploaded,
            long failedCount,
            List<NamedCount> statusDistribution,
            List<NamedCount> typeDistribution,
            List<TimeSeriesPoint> uploadsOverTime,
            List<StorageGrowthPoint> storageOverTime,
            PagedResponse<DocumentActivityItem> recentDocuments
    ) {
    }

    public record AiUsageAnalyticsResponse(
            long totalChatRequests,
            long totalSearchRequests,
            long successfulRequests,
            long failedRequests,
            long quotaExceededRequests,
            Double averageLatencyMs,
            List<AiUsageSeriesPoint> requestsOverTime
    ) {
    }

    public record KnowledgeBaseActivity(
            UUID knowledgeBaseId,
            String knowledgeBaseName,
            long conversationCount,
            long messageCount
    ) {
    }

    public record ConversationAnalyticsResponse(
            long totalConversations,
            long totalMessages,
            double averageMessagesPerConversation,
            List<TimeSeriesPoint> conversationsOverTime,
            List<KnowledgeBaseActivity> mostActiveKnowledgeBases,
            PagedResponse<RecentConversation> recentConversations
    ) {
    }

    public record SearchKnowledgeBaseCount(
            UUID knowledgeBaseId,
            String knowledgeBaseName,
            long searchCount
    ) {
    }

    public record SearchAnalyticsResponse(
            long totalSearches,
            long noResultSearches,
            Double averageResultCount,
            Double averageLatencyMs,
            List<TimeSeriesPoint> searchesOverTime,
            List<SearchKnowledgeBaseCount> topKnowledgeBases
    ) {
    }

    public record MemberActivityItem(
            UUID userId,
            String fullName,
            String email,
            String roleName,
            String status,
            Instant lastLoginAt,
            long actionCount
    ) {
    }

    public record TeamAnalyticsResponse(
            long totalMembers,
            long activeMembers,
            long pendingInvitations,
            List<NamedCount> roleDistribution,
            PagedResponse<MemberActivityItem> memberActivity
    ) {
    }
}
