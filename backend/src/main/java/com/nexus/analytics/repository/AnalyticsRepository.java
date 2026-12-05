package com.nexus.analytics.repository;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.common.response.PagedResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public class AnalyticsRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public AnalyticsRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final String DOC_AUTH_FILTER = """
            WHERE (:kbId::uuid IS NULL OR d.knowledge_base_id = :kbId)
              AND (:wsId::uuid IS NULL OR kb.workspace_id = :wsId)
              AND (:since::timestamptz IS NULL OR d.created_at >= :since)
              AND (
                  (:orgId::uuid IS NULL AND (
                      kb.organization_id IS NULL
                      OR EXISTS (
                          SELECT 1 FROM organization_members om
                          WHERE om.organization_id = kb.organization_id
                            AND om.user_id = :userId
                            AND om.status = 'ACTIVE'
                      )
                  ))
                  OR (
                      :orgId::uuid IS NOT NULL
                      AND kb.organization_id = :orgId
                      AND EXISTS (
                          SELECT 1 FROM organization_members om
                          WHERE om.organization_id = kb.organization_id
                            AND om.user_id = :userId
                            AND om.status = 'ACTIVE'
                      )
                  )
              )
              AND (
                  kb.created_by = :userId
                  OR d.uploaded_by = :userId
                  OR (
                      kb.workspace_id IS NOT NULL
                      AND EXISTS (
                          SELECT 1 FROM workspace_members wm
                          WHERE wm.workspace_id = kb.workspace_id
                            AND wm.user_id = :userId
                      )
                  )
              )
            """;

    private static final String KB_AUTH_FILTER = """
            WHERE kb.status = 'ACTIVE'
              AND (:kbId::uuid IS NULL OR kb.id = :kbId)
              AND (:wsId::uuid IS NULL OR kb.workspace_id = :wsId)
              AND (
                  (:orgId::uuid IS NULL AND (
                      kb.organization_id IS NULL
                      OR EXISTS (
                          SELECT 1 FROM organization_members om
                          WHERE om.organization_id = kb.organization_id
                            AND om.user_id = :userId
                            AND om.status = 'ACTIVE'
                      )
                  ))
                  OR (
                      :orgId::uuid IS NOT NULL
                      AND kb.organization_id = :orgId
                      AND EXISTS (
                          SELECT 1 FROM organization_members om
                          WHERE om.organization_id = kb.organization_id
                            AND om.user_id = :userId
                            AND om.status = 'ACTIVE'
                      )
                  )
              )
              AND (
                  kb.created_by = :userId
                  OR (
                      kb.workspace_id IS NOT NULL
                      AND EXISTS (
                          SELECT 1 FROM workspace_members wm
                          WHERE wm.workspace_id = kb.workspace_id
                            AND wm.user_id = :userId
                      )
                  )
              )
            """;

    private static final String EVENT_SCOPE_FILTER = """
            WHERE (:since::timestamptz IS NULL OR ae.created_at >= :since)
              AND (:kbId::uuid IS NULL OR ae.knowledge_base_id = :kbId)
              AND (:wsId::uuid IS NULL OR ae.workspace_id = :wsId)
              AND (
                  (:orgId::uuid IS NULL AND (ae.user_id = :userId OR ae.organization_id IS NULL))
                  OR (:orgId::uuid IS NOT NULL AND ae.organization_id = :orgId)
              )
            """;

    private static MapSqlParameterSource baseParams(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since
    ) {
        return new MapSqlParameterSource()
                .addValue("userId", userId)
                .addValue("orgId", orgId)
                .addValue("wsId", wsId)
                .addValue("kbId", kbId)
                .addValue("since", since != null ? Timestamp.from(since) : null);
    }

    public AnalyticsDto.OverviewResponse fetchOverview(
            UUID userId, UUID orgId, UUID wsId, UUID kbId
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, null);

        String docAggSql = """
                SELECT
                    COUNT(*) AS total_docs,
                    COUNT(*) FILTER (WHERE d.status = 'INDEXED') AS indexed_docs,
                    COUNT(*) FILTER (WHERE d.status IN ('UPLOADING', 'UPLOADED', 'PROCESSING', 'PROCESSED')) AS processing_docs,
                    COUNT(*) FILTER (WHERE d.status = 'FAILED') AS failed_docs,
                    COALESCE(SUM(d.file_size), 0) AS storage_bytes
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER;

        long[] docCounts = jdbc.queryForObject(docAggSql, params, (rs, rowNum) -> new long[]{
                rs.getLong("total_docs"),
                rs.getLong("indexed_docs"),
                rs.getLong("processing_docs"),
                rs.getLong("failed_docs"),
                rs.getLong("storage_bytes")
        });
        if (docCounts == null) {
            docCounts = new long[]{0, 0, 0, 0, 0};
        }

        Long kbCount = jdbc.queryForObject(
                "SELECT COUNT(*) FROM knowledge_bases kb " + KB_AUTH_FILTER, params, Long.class);

        String convAggSql = """
                SELECT
                    COUNT(DISTINCT c.id) AS total_convs,
                    COUNT(m.id) AS total_msgs
                FROM conversations c
                LEFT JOIN chat_messages m ON m.conversation_id = c.id
                LEFT JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                WHERE c.user_id = :userId
                  AND (:kbId::uuid IS NULL OR c.knowledge_base_id = :kbId)
                  AND (:wsId::uuid IS NULL OR kb.workspace_id = :wsId)
                  AND (:orgId::uuid IS NULL OR kb.organization_id = :orgId OR c.knowledge_base_id IS NULL)
                """;
        long[] convCounts = jdbc.queryForObject(convAggSql, params, (rs, rowNum) -> new long[]{
                rs.getLong("total_convs"),
                rs.getLong("total_msgs")
        });
        if (convCounts == null) {
            convCounts = new long[]{0, 0};
        }

        String searchCountSql = """
                SELECT COUNT(*)
                FROM analytics_events ae
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')
                """;
        Long totalSearches = jdbc.queryForObject(searchCountSql, params, Long.class);

        long activeMembers = 1L;
        if (orgId != null) {
            Long orgMembers = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM organization_members WHERE organization_id = :orgId AND status = 'ACTIVE'",
                    params, Long.class);
            activeMembers = orgMembers != null ? orgMembers : 0L;
        }

        List<AnalyticsDto.RecentDocument> recentDocs = jdbc.query(
                """
                SELECT d.id, d.original_filename, d.status, d.created_at
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " ORDER BY d.created_at DESC LIMIT 5",
                params,
                (rs, rowNum) -> new AnalyticsDto.RecentDocument(
                        rs.getObject("id", UUID.class),
                        rs.getString("original_filename"),
                        rs.getString("status"),
                        rs.getTimestamp("created_at").toInstant()
                )
        );

        List<AnalyticsDto.RecentConversation> recentConvs = jdbc.query(
                """
                SELECT c.id, c.title, c.updated_at
                FROM conversations c
                LEFT JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                WHERE c.user_id = :userId
                  AND (:kbId::uuid IS NULL OR c.knowledge_base_id = :kbId)
                  AND (:wsId::uuid IS NULL OR kb.workspace_id = :wsId)
                  AND (:orgId::uuid IS NULL OR kb.organization_id = :orgId OR c.knowledge_base_id IS NULL)
                ORDER BY c.updated_at DESC
                LIMIT 5
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.RecentConversation(
                        rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getTimestamp("updated_at").toInstant()
                )
        );

        return new AnalyticsDto.OverviewResponse(
                docCounts[0],
                docCounts[1],
                docCounts[2],
                docCounts[3],
                kbCount != null ? kbCount : 0L,
                convCounts[0],
                convCounts[1],
                totalSearches != null ? totalSearches : 0L,
                docCounts[4],
                activeMembers,
                recentDocs,
                recentConvs
        );
    }

    public AnalyticsDto.DocumentAnalyticsResponse fetchDocumentAnalytics(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since, int page, int size
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, since)
                .addValue("limit", size)
                .addValue("offset", page * size);

        long[] totals = jdbc.queryForObject(
                """
                SELECT
                    COUNT(*) AS total_uploaded,
                    COUNT(*) FILTER (WHERE d.status = 'FAILED') AS failed_count
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER,
                params,
                (rs, rowNum) -> new long[]{rs.getLong("total_uploaded"), rs.getLong("failed_count")}
        );
        if (totals == null) {
            totals = new long[]{0, 0};
        }

        List<AnalyticsDto.NamedCount> statusDist = jdbc.query(
                """
                SELECT d.status AS name, COUNT(*) AS cnt
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " GROUP BY d.status ORDER BY cnt DESC",
                params,
                (rs, rowNum) -> new AnalyticsDto.NamedCount(rs.getString("name"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.NamedCount> typeDist = jdbc.query(
                """
                SELECT UPPER(COALESCE(NULLIF(d.file_extension, ''), d.file_type)) AS name, COUNT(*) AS cnt
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " GROUP BY 1 ORDER BY cnt DESC",
                params,
                (rs, rowNum) -> new AnalyticsDto.NamedCount(rs.getString("name"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.TimeSeriesPoint> uploadsOverTime = jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', d.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COUNT(*) AS cnt
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " GROUP BY 1 ORDER BY 1 ASC",
                params,
                (rs, rowNum) -> new AnalyticsDto.TimeSeriesPoint(rs.getString("day"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.StorageGrowthPoint> storageOverTime = jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', d.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COALESCE(SUM(d.file_size), 0) AS bytes
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " GROUP BY 1 ORDER BY 1 ASC",
                params,
                (rs, rowNum) -> new AnalyticsDto.StorageGrowthPoint(rs.getString("day"), rs.getLong("bytes"))
        );

        List<AnalyticsDto.DocumentActivityItem> items = jdbc.query(
                """
                SELECT d.id, d.original_filename, d.file_type, d.file_size, d.status,
                       kb.name AS kb_name, d.created_at
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " ORDER BY d.created_at DESC LIMIT :limit OFFSET :offset",
                params,
                (rs, rowNum) -> new AnalyticsDto.DocumentActivityItem(
                        rs.getObject("id", UUID.class),
                        rs.getString("original_filename"),
                        rs.getString("file_type"),
                        rs.getLong("file_size"),
                        rs.getString("status"),
                        rs.getString("kb_name"),
                        rs.getTimestamp("created_at").toInstant()
                )
        );

        long totalElements = totals[0];
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
        PagedResponse<AnalyticsDto.DocumentActivityItem> paged = new PagedResponse<>(
                items, page, size, totalElements, totalPages, page + 1 < totalPages, page > 0
        );

        return new AnalyticsDto.DocumentAnalyticsResponse(
                totals[0], totals[1], statusDist, typeDist, uploadsOverTime, storageOverTime, paged
        );
    }

    public AnalyticsDto.AiUsageAnalyticsResponse fetchAiUsageAnalytics(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, since);

        String aggSql = """
                SELECT
                    COUNT(*) FILTER (WHERE ae.event_type IN ('CHAT_COMPLETED', 'CHAT_FAILED', 'CHAT_QUOTA_EXCEEDED')) AS chat_reqs,
                    COUNT(*) FILTER (WHERE ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')) AS search_reqs,
                    COUNT(*) FILTER (WHERE ae.status = 'SUCCESS') AS success_reqs,
                    COUNT(*) FILTER (WHERE ae.status = 'FAILED') AS failed_reqs,
                    COUNT(*) FILTER (WHERE ae.status = 'QUOTA_EXCEEDED') AS quota_reqs,
                    AVG(ae.duration_ms) FILTER (WHERE ae.duration_ms IS NOT NULL) AS avg_latency
                FROM analytics_events ae
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN (
                      'CHAT_COMPLETED', 'CHAT_FAILED', 'CHAT_QUOTA_EXCEEDED',
                      'SEARCH_EXECUTED', 'SEARCH_NO_RESULTS'
                  )
                """;

        AnalyticsDto.AiUsageAnalyticsResponse base = jdbc.queryForObject(aggSql, params, (rs, rowNum) -> {
            Double avg = rs.getObject("avg_latency") != null ? rs.getDouble("avg_latency") : null;
            return new AnalyticsDto.AiUsageAnalyticsResponse(
                    rs.getLong("chat_reqs"),
                    rs.getLong("search_reqs"),
                    rs.getLong("success_reqs"),
                    rs.getLong("failed_reqs"),
                    rs.getLong("quota_reqs"),
                    avg,
                    List.of()
            );
        });

        List<AnalyticsDto.AiUsageSeriesPoint> series = jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', ae.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COUNT(*) FILTER (WHERE ae.event_type IN ('CHAT_COMPLETED', 'CHAT_FAILED', 'CHAT_QUOTA_EXCEEDED')) AS chat_cnt,
                       COUNT(*) FILTER (WHERE ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')) AS search_cnt,
                       COUNT(*) FILTER (WHERE ae.status IN ('FAILED', 'QUOTA_EXCEEDED')) AS failed_cnt
                FROM analytics_events ae
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN (
                      'CHAT_COMPLETED', 'CHAT_FAILED', 'CHAT_QUOTA_EXCEEDED',
                      'SEARCH_EXECUTED', 'SEARCH_NO_RESULTS'
                  )
                GROUP BY 1
                ORDER BY 1 ASC
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.AiUsageSeriesPoint(
                        rs.getString("day"),
                        rs.getLong("chat_cnt"),
                        rs.getLong("search_cnt"),
                        rs.getLong("failed_cnt")
                )
        );

        if (base == null) {
            return new AnalyticsDto.AiUsageAnalyticsResponse(0, 0, 0, 0, 0, null, series);
        }
        return new AnalyticsDto.AiUsageAnalyticsResponse(
                base.totalChatRequests(),
                base.totalSearchRequests(),
                base.successfulRequests(),
                base.failedRequests(),
                base.quotaExceededRequests(),
                base.averageLatencyMs(),
                series
        );
    }

    public AnalyticsDto.ConversationAnalyticsResponse fetchConversationAnalytics(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since, int page, int size
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, since)
                .addValue("limit", size)
                .addValue("offset", page * size);

        String scopeWhere = """
                WHERE c.user_id = :userId
                  AND (:since::timestamptz IS NULL OR c.created_at >= :since)
                  AND (:kbId::uuid IS NULL OR c.knowledge_base_id = :kbId)
                  AND (:wsId::uuid IS NULL OR kb.workspace_id = :wsId)
                  AND (:orgId::uuid IS NULL OR kb.organization_id = :orgId OR c.knowledge_base_id IS NULL)
                """;

        long[] totals = jdbc.queryForObject(
                """
                SELECT COUNT(DISTINCT c.id) AS total_convs, COUNT(m.id) AS total_msgs
                FROM conversations c
                LEFT JOIN chat_messages m ON m.conversation_id = c.id
                LEFT JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                """ + scopeWhere,
                params,
                (rs, rowNum) -> new long[]{rs.getLong("total_convs"), rs.getLong("total_msgs")}
        );
        if (totals == null) {
            totals = new long[]{0, 0};
        }

        double avgMsgs = totals[0] > 0 ? Math.round(((double) totals[1] / totals[0]) * 100.0d) / 100.0d : 0.0d;

        List<AnalyticsDto.TimeSeriesPoint> overTime = jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', c.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COUNT(*) AS cnt
                FROM conversations c
                LEFT JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                """ + scopeWhere + " GROUP BY 1 ORDER BY 1 ASC",
                params,
                (rs, rowNum) -> new AnalyticsDto.TimeSeriesPoint(rs.getString("day"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.KnowledgeBaseActivity> topKbs = jdbc.query(
                """
                SELECT kb.id AS kb_id, kb.name AS kb_name,
                       COUNT(DISTINCT c.id) AS conv_cnt,
                       COUNT(m.id) AS msg_cnt
                FROM conversations c
                INNER JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                LEFT JOIN chat_messages m ON m.conversation_id = c.id
                """ + scopeWhere + " GROUP BY kb.id, kb.name ORDER BY msg_cnt DESC, conv_cnt DESC LIMIT 5",
                params,
                (rs, rowNum) -> new AnalyticsDto.KnowledgeBaseActivity(
                        rs.getObject("kb_id", UUID.class),
                        rs.getString("kb_name"),
                        rs.getLong("conv_cnt"),
                        rs.getLong("msg_cnt")
                )
        );

        List<AnalyticsDto.RecentConversation> recent = jdbc.query(
                """
                SELECT c.id, c.title, c.updated_at
                FROM conversations c
                LEFT JOIN knowledge_bases kb ON kb.id = c.knowledge_base_id
                """ + scopeWhere + " ORDER BY c.updated_at DESC LIMIT :limit OFFSET :offset",
                params,
                (rs, rowNum) -> new AnalyticsDto.RecentConversation(
                        rs.getObject("id", UUID.class),
                        rs.getString("title"),
                        rs.getTimestamp("updated_at").toInstant()
                )
        );

        long totalElements = totals[0];
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
        PagedResponse<AnalyticsDto.RecentConversation> paged = new PagedResponse<>(
                recent, page, size, totalElements, totalPages, page + 1 < totalPages, page > 0
        );

        return new AnalyticsDto.ConversationAnalyticsResponse(
                totals[0], totals[1], avgMsgs, overTime, topKbs, paged
        );
    }

    public AnalyticsDto.SearchAnalyticsResponse fetchSearchAnalytics(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, since);

        String aggSql = """
                SELECT
                    COUNT(*) AS total_searches,
                    COUNT(*) FILTER (WHERE ae.event_type = 'SEARCH_NO_RESULTS') AS no_results,
                    AVG(ae.result_count) FILTER (WHERE ae.result_count IS NOT NULL) AS avg_results,
                    AVG(ae.duration_ms) FILTER (WHERE ae.duration_ms IS NOT NULL) AS avg_latency
                FROM analytics_events ae
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')
                """;

        AnalyticsDto.SearchAnalyticsResponse base = jdbc.queryForObject(aggSql, params, (rs, rowNum) -> {
            Double avgRes = rs.getObject("avg_results") != null ? rs.getDouble("avg_results") : null;
            Double avgLat = rs.getObject("avg_latency") != null ? rs.getDouble("avg_latency") : null;
            return new AnalyticsDto.SearchAnalyticsResponse(
                    rs.getLong("total_searches"),
                    rs.getLong("no_results"),
                    avgRes,
                    avgLat,
                    List.of(),
                    List.of()
            );
        });

        List<AnalyticsDto.TimeSeriesPoint> overTime = jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', ae.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COUNT(*) AS cnt
                FROM analytics_events ae
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')
                GROUP BY 1 ORDER BY 1 ASC
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.TimeSeriesPoint(rs.getString("day"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.SearchKnowledgeBaseCount> topKbs = jdbc.query(
                """
                SELECT kb.id AS kb_id, kb.name AS kb_name, COUNT(*) AS cnt
                FROM analytics_events ae
                INNER JOIN knowledge_bases kb ON kb.id = ae.knowledge_base_id
                """ + EVENT_SCOPE_FILTER + """
                  AND ae.event_type IN ('SEARCH_EXECUTED', 'SEARCH_NO_RESULTS')
                GROUP BY kb.id, kb.name
                ORDER BY cnt DESC
                LIMIT 5
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.SearchKnowledgeBaseCount(
                        rs.getObject("kb_id", UUID.class),
                        rs.getString("kb_name"),
                        rs.getLong("cnt")
                )
        );

        if (base == null) {
            return new AnalyticsDto.SearchAnalyticsResponse(0, 0, null, null, overTime, topKbs);
        }
        return new AnalyticsDto.SearchAnalyticsResponse(
                base.totalSearches(),
                base.noResultSearches(),
                base.averageResultCount(),
                base.averageLatencyMs(),
                overTime,
                topKbs
        );
    }

    public AnalyticsDto.TeamAnalyticsResponse fetchTeamAnalytics(UUID orgId, int page, int size) {
        if (orgId == null) {
            return new AnalyticsDto.TeamAnalyticsResponse(
                    0, 0, 0, List.of(), new PagedResponse<>(List.of(), page, size, 0, 0, false, false)
            );
        }

        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("orgId", orgId)
                .addValue("limit", size)
                .addValue("offset", page * size);

        long[] totals = jdbc.queryForObject(
                """
                SELECT
                    COUNT(*) AS total_members,
                    COUNT(*) FILTER (WHERE status = 'ACTIVE') AS active_members,
                    COUNT(*) FILTER (WHERE status = 'INVITED') AS invited_members
                FROM organization_members
                WHERE organization_id = :orgId
                """,
                params,
                (rs, rowNum) -> new long[]{
                        rs.getLong("total_members"),
                        rs.getLong("active_members"),
                        rs.getLong("invited_members")
                }
        );
        if (totals == null) {
            totals = new long[]{0, 0, 0};
        }

        List<AnalyticsDto.NamedCount> roles = jdbc.query(
                """
                SELECT r.name AS role_name, COUNT(*) AS cnt
                FROM organization_members om
                INNER JOIN roles r ON r.id = om.role_id
                WHERE om.organization_id = :orgId
                GROUP BY r.name
                ORDER BY cnt DESC
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.NamedCount(rs.getString("role_name"), rs.getLong("cnt"))
        );

        List<AnalyticsDto.MemberActivityItem> members = jdbc.query(
                """
                SELECT u.id AS user_id, u.full_name, u.email, r.name AS role_name,
                       om.status, u.last_login_at,
                       COUNT(ae.id) AS action_cnt
                FROM organization_members om
                INNER JOIN users u ON u.id = om.user_id
                INNER JOIN roles r ON r.id = om.role_id
                LEFT JOIN analytics_events ae ON ae.user_id = u.id AND ae.organization_id = :orgId
                WHERE om.organization_id = :orgId
                GROUP BY u.id, u.full_name, u.email, r.name, om.status, u.last_login_at
                ORDER BY action_cnt DESC, u.full_name ASC
                LIMIT :limit OFFSET :offset
                """,
                params,
                (rs, rowNum) -> new AnalyticsDto.MemberActivityItem(
                        rs.getObject("user_id", UUID.class),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("role_name"),
                        rs.getString("status"),
                        rs.getTimestamp("last_login_at") != null
                                ? rs.getTimestamp("last_login_at").toInstant() : null,
                        rs.getLong("action_cnt")
                )
        );

        long totalElements = totals[0];
        int totalPages = size > 0 ? (int) Math.ceil((double) totalElements / size) : 0;
        PagedResponse<AnalyticsDto.MemberActivityItem> paged = new PagedResponse<>(
                members, page, size, totalElements, totalPages, page + 1 < totalPages, page > 0
        );

        return new AnalyticsDto.TeamAnalyticsResponse(
                totals[0], totals[1], totals[2], roles, paged
        );
    }

    public List<AnalyticsDto.DocumentProcessingPoint> fetchLegacyDocumentProcessing(
            UUID userId, UUID orgId, UUID wsId, UUID kbId, Instant since
    ) {
        MapSqlParameterSource params = baseParams(userId, orgId, wsId, kbId, since);
        return jdbc.query(
                """
                SELECT TO_CHAR(DATE_TRUNC('day', d.created_at AT TIME ZONE 'UTC'), 'YYYY-MM-DD') AS day,
                       COUNT(*) FILTER (WHERE d.status = 'INDEXED') AS indexed_cnt,
                       COUNT(*) FILTER (WHERE d.status = 'FAILED') AS failed_cnt
                FROM documents d
                INNER JOIN knowledge_bases kb ON kb.id = d.knowledge_base_id
                """ + DOC_AUTH_FILTER + " GROUP BY 1 ORDER BY 1 ASC",
                params,
                (rs, rowNum) -> new AnalyticsDto.DocumentProcessingPoint(
                        rs.getString("day"),
                        rs.getLong("indexed_cnt"),
                        rs.getLong("failed_cnt")
                )
        );
    }
}
