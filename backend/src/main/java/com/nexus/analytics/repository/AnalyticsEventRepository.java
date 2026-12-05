package com.nexus.analytics.repository;

import com.nexus.analytics.entity.AnalyticsEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.UUID;

public interface AnalyticsEventRepository extends JpaRepository<AnalyticsEvent, UUID> {

    long deleteByCreatedAtBefore(Instant cutoff);
}
