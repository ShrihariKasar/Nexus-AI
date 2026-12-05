package com.nexus.analytics.service;

import com.nexus.analytics.entity.AnalyticsEvent;
import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.repository.AnalyticsEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

@Service
public class AnalyticsEventService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsEventService.class);

    private final AnalyticsEventRepository eventRepository;

    public AnalyticsEventService(AnalyticsEventRepository eventRepository) {
        this.eventRepository = eventRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(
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
        if (eventType == null) {
            return;
        }
        String safeCorrelationId = (correlationId != null && !correlationId.isBlank() && !"none".equals(correlationId))
                ? (correlationId.length() > 64 ? correlationId.substring(0, 64) : correlationId)
                : null;
        try {
            AnalyticsEvent event = new AnalyticsEvent(
                    organizationId,
                    workspaceId,
                    knowledgeBaseId,
                    userId,
                    eventType,
                    status,
                    durationMs,
                    resultCount,
                    safeCorrelationId,
                    metadata
            );
            eventRepository.saveAndFlush(event);
        } catch (DataIntegrityViolationException ex) {
            // Duplicate (event_type, correlation_id) on retry — ignore idempotently
            log.debug("Skipped duplicate analytics event type={} corrId={}", eventType, safeCorrelationId);
        } catch (Exception ex) {
            // Analytics tracking must never break primary user flows
            log.warn("Failed to record analytics event {}: {}", eventType, ex.getMessage());
        }
    }

    @Transactional
    public long purgeOlderThanDays(int retentionDays) {
        if (retentionDays <= 0) {
            return 0L;
        }
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        return eventRepository.deleteByCreatedAtBefore(cutoff);
    }
}
