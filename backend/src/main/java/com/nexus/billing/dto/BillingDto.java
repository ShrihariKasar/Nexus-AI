package com.nexus.billing.dto;

import java.time.Instant;
import java.util.UUID;

public final class BillingDto {

    private BillingDto() {
    }

    public record BillingPlanResponse(
            String planName,
            long documentsUsed,
            long documentsLimit,
            long storageUsedBytes,
            long storageLimitBytes,
            long queriesUsed,
            long queriesLimit
    ) {
    }

    public record BillingHistoryItem(
            UUID id,
            Instant date,
            String description,
            double amount,
            String status
    ) {
    }
}
