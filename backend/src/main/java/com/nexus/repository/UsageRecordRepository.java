package com.nexus.repository;

import com.nexus.entity.UsageRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface UsageRecordRepository extends JpaRepository<UsageRecord, UUID> {

    @Query("SELECT COALESCE(SUM(u.quantity), 0) FROM UsageRecord u " +
           "WHERE u.workspace.id = :workspaceId AND u.metricType = :metricType AND u.recordedAt >= :since")
    Long sumUsageSince(
            @Param("workspaceId") UUID workspaceId,
            @Param("metricType") String metricType,
            @Param("since") Instant since
    );

    List<UsageRecord> findByWorkspaceIdAndRecordedAtAfterOrderByRecordedAtAsc(
            UUID workspaceId,
            Instant since
    );

    @Query("SELECT CAST(u.recordedAt AS date) as day, SUM(u.quantity) as total " +
           "FROM UsageRecord u " +
           "WHERE u.workspace.id = :workspaceId AND u.metricType = :metricType AND u.recordedAt >= :since " +
           "GROUP BY CAST(u.recordedAt AS date) " +
           "ORDER BY CAST(u.recordedAt AS date) ASC")
    List<Object[]> findDailyUsageAggregation(
            @Param("workspaceId") UUID workspaceId,
            @Param("metricType") String metricType,
            @Param("since") Instant since
    );
}
