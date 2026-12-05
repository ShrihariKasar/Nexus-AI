package com.nexus.analytics.controller;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.analytics.service.AnalyticsService;
import com.nexus.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/analytics")
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Analytics", description = "Dashboard statistics and usage intelligence endpoints")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get legacy dashboard overview statistics")
    public ResponseEntity<ApiResponse<AnalyticsDto.DashboardStats>> getDashboardStats() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardStats()));
    }

    @GetMapping
    @Operation(summary = "Get legacy analytics time-series data")
    public ResponseEntity<ApiResponse<AnalyticsDto.AnalyticsData>> getAnalytics(
            @RequestParam(required = false) String period
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getAnalytics(period)));
    }

    @GetMapping("/overview")
    @Operation(summary = "Get complete overview analytics cards and recent activity")
    public ResponseEntity<ApiResponse<AnalyticsDto.OverviewResponse>> getOverview(
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(required = false) UUID knowledgeBaseId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getOverview(workspaceId, knowledgeBaseId)));
    }

    @GetMapping("/documents")
    @Operation(summary = "Get document ingestion, status, type, and storage analytics")
    public ResponseEntity<ApiResponse<AnalyticsDto.DocumentAnalyticsResponse>> getDocumentAnalytics(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(required = false) UUID knowledgeBaseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getDocumentAnalytics(period, workspaceId, knowledgeBaseId, page, size)
        ));
    }

    @GetMapping("/ai-usage")
    @Operation(summary = "Get AI chat & search usage, quota errors, and latency analytics")
    public ResponseEntity<ApiResponse<AnalyticsDto.AiUsageAnalyticsResponse>> getAiUsageAnalytics(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(required = false) UUID knowledgeBaseId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getAiUsageAnalytics(period, workspaceId, knowledgeBaseId)
        ));
    }

    @GetMapping("/conversations")
    @Operation(summary = "Get active conversation and message analytics")
    public ResponseEntity<ApiResponse<AnalyticsDto.ConversationAnalyticsResponse>> getConversationAnalytics(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(required = false) UUID knowledgeBaseId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getConversationAnalytics(period, workspaceId, knowledgeBaseId, page, size)
        ));
    }

    @GetMapping("/search")
    @Operation(summary = "Get semantic search volume, zero-result rate, and top KB analytics")
    public ResponseEntity<ApiResponse<AnalyticsDto.SearchAnalyticsResponse>> getSearchAnalytics(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) UUID workspaceId,
            @RequestParam(required = false) UUID knowledgeBaseId
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                analyticsService.getSearchAnalytics(period, workspaceId, knowledgeBaseId)
        ));
    }

    @GetMapping("/team")
    @Operation(summary = "Get organization member and role distribution analytics (admin only)")
    public ResponseEntity<ApiResponse<AnalyticsDto.TeamAnalyticsResponse>> getTeamAnalytics(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getTeamAnalytics(page, size)));
    }
}
