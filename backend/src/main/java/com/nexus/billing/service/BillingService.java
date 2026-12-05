package com.nexus.billing.service;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.analytics.service.AnalyticsService;
import com.nexus.billing.dto.BillingDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BillingService {

    private static final long FREE_DOCUMENTS_LIMIT = 10L;
    private static final long FREE_STORAGE_LIMIT_BYTES = 52_428_800L;
    private static final long FREE_QUERIES_LIMIT = 100L;

    private final AnalyticsService analyticsService;

    public BillingService(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @Transactional(readOnly = true)
    public BillingDto.BillingPlanResponse getActivePlan() {
        AnalyticsDto.OverviewResponse overview = analyticsService.getOverview(null, null);
        long queriesUsed = overview.totalChatMessages() + overview.totalSearches();

        return new BillingDto.BillingPlanResponse(
                "FREE",
                overview.totalDocuments(),
                FREE_DOCUMENTS_LIMIT,
                overview.totalStorageUsedBytes(),
                FREE_STORAGE_LIMIT_BYTES,
                queriesUsed,
                FREE_QUERIES_LIMIT
        );
    }

    @Transactional(readOnly = true)
    public List<BillingDto.BillingHistoryItem> getBillingHistory() {
        // Ensure caller is authenticated via analyticsService scope check; FREE tier has no paid invoices.
        analyticsService.getOverview(null, null);
        return List.of();
    }
}
