package com.nexus.analytics.service;

import com.nexus.analytics.dto.AnalyticsDto;
import com.nexus.analytics.repository.AnalyticsRepository;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import com.nexus.workspace.repository.WorkspaceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class AnalyticsService {

    private static final Set<String> ADMIN_ROLE_NAMES = Set.of("OWNER", "ADMIN", "ORG_ADMIN");

    private final AnalyticsRepository analyticsRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final KnowledgeBaseRepository knowledgeBaseRepository;

    public AnalyticsService(
            AnalyticsRepository analyticsRepository,
            OrganizationMemberRepository organizationMemberRepository,
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            KnowledgeBaseRepository knowledgeBaseRepository
    ) {
        this.analyticsRepository = analyticsRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.DashboardStats getDashboardStats() {
        AnalyticsDto.OverviewResponse overview = getOverview(null, null);
        return new AnalyticsDto.DashboardStats(
                overview.totalDocuments(),
                overview.totalKnowledgeBases(),
                overview.totalChatMessages() + overview.totalSearches(),
                overview.totalStorageUsedBytes(),
                overview.recentDocuments(),
                overview.recentConversations()
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.AnalyticsData getAnalytics(String period) {
        ScopeContext scope = resolveAuthorizedScope(null, null);
        Instant since = parsePeriodSince(period);

        AnalyticsDto.AiUsageAnalyticsResponse aiUsage = analyticsRepository.fetchAiUsageAnalytics(
                scope.userId(), scope.orgId(), null, null, since
        );
        List<AnalyticsDto.QueryVolumePoint> queryVolume = aiUsage.requestsOverTime().stream()
                .map(p -> new AnalyticsDto.QueryVolumePoint(p.date(), p.chatCount() + p.searchCount()))
                .toList();
        List<AnalyticsDto.DocumentProcessingPoint> docProcessing =
                analyticsRepository.fetchLegacyDocumentProcessing(scope.userId(), scope.orgId(), null, null, since);
        AnalyticsDto.DocumentAnalyticsResponse docAnalytics = analyticsRepository.fetchDocumentAnalytics(
                scope.userId(), scope.orgId(), null, null, since, 0, 5
        );

        return new AnalyticsDto.AnalyticsData(
                queryVolume,
                docProcessing,
                docAnalytics.storageOverTime()
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.OverviewResponse getOverview(UUID workspaceId, UUID knowledgeBaseId) {
        ScopeContext scope = resolveAuthorizedScope(workspaceId, knowledgeBaseId);
        return analyticsRepository.fetchOverview(
                scope.userId(), scope.orgId(), scope.workspaceId(), scope.knowledgeBaseId()
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.DocumentAnalyticsResponse getDocumentAnalytics(
            String period, UUID workspaceId, UUID knowledgeBaseId, int page, int size
    ) {
        ScopeContext scope = resolveAuthorizedScope(workspaceId, knowledgeBaseId);
        Instant since = parsePeriodSince(period);
        return analyticsRepository.fetchDocumentAnalytics(
                scope.userId(), scope.orgId(), scope.workspaceId(), scope.knowledgeBaseId(),
                since, Math.max(0, page), clampPageSize(size)
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.AiUsageAnalyticsResponse getAiUsageAnalytics(
            String period, UUID workspaceId, UUID knowledgeBaseId
    ) {
        ScopeContext scope = resolveAuthorizedScope(workspaceId, knowledgeBaseId);
        Instant since = parsePeriodSince(period);
        return analyticsRepository.fetchAiUsageAnalytics(
                scope.userId(), scope.orgId(), scope.workspaceId(), scope.knowledgeBaseId(), since
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.ConversationAnalyticsResponse getConversationAnalytics(
            String period, UUID workspaceId, UUID knowledgeBaseId, int page, int size
    ) {
        ScopeContext scope = resolveAuthorizedScope(workspaceId, knowledgeBaseId);
        Instant since = parsePeriodSince(period);
        return analyticsRepository.fetchConversationAnalytics(
                scope.userId(), scope.orgId(), scope.workspaceId(), scope.knowledgeBaseId(),
                since, Math.max(0, page), clampPageSize(size)
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.SearchAnalyticsResponse getSearchAnalytics(
            String period, UUID workspaceId, UUID knowledgeBaseId
    ) {
        ScopeContext scope = resolveAuthorizedScope(workspaceId, knowledgeBaseId);
        Instant since = parsePeriodSince(period);
        return analyticsRepository.fetchSearchAnalytics(
                scope.userId(), scope.orgId(), scope.workspaceId(), scope.knowledgeBaseId(), since
        );
    }

    @Transactional(readOnly = true)
    public AnalyticsDto.TeamAnalyticsResponse getTeamAnalytics(int page, int size) {
        UUID userId = requireAuthenticatedUserId();
        UUID orgId = TenantContext.getOrganizationId().orElse(null);
        if (orgId == null) {
            return analyticsRepository.fetchTeamAnalytics(null, Math.max(0, page), clampPageSize(size));
        }

        OrganizationMember membership = organizationMemberRepository
                .findByOrganizationIdAndUserId(orgId, userId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new ForbiddenException("User is not an active member of active tenant organization"));

        String roleName = membership.getRole() != null && membership.getRole().getName() != null
                ? membership.getRole().getName().toUpperCase(Locale.ROOT)
                : "";
        if (!ADMIN_ROLE_NAMES.contains(roleName)) {
            throw new ForbiddenException("Organization administrator privileges required for team analytics");
        }

        return analyticsRepository.fetchTeamAnalytics(orgId, Math.max(0, page), clampPageSize(size));
    }

    private ScopeContext resolveAuthorizedScope(UUID workspaceId, UUID knowledgeBaseId) {
        UUID userId = requireAuthenticatedUserId();
        UUID orgId = TenantContext.getOrganizationId().orElse(null);

        if (orgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                orgId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }

        if (workspaceId != null) {
            Workspace ws = workspaceRepository.findById(workspaceId)
                    .orElseThrow(() -> new ResourceNotFoundException("Workspace", workspaceId));
            if (orgId != null && !ws.getOrganization().getId().equals(orgId)) {
                throw new ForbiddenException("Workspace does not belong to active tenant organization");
            }
            if (!workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, userId)) {
                throw new ForbiddenException("Access denied to workspace");
            }
        }

        if (knowledgeBaseId != null) {
            KnowledgeBase kb = knowledgeBaseRepository.findById(knowledgeBaseId)
                    .filter(k -> k.getStatus() == KnowledgeBaseStatus.ACTIVE)
                    .orElseThrow(() -> new ResourceNotFoundException("KnowledgeBase", knowledgeBaseId));
            if (orgId != null && kb.getOrganization() != null && !kb.getOrganization().getId().equals(orgId)) {
                throw new ForbiddenException("Knowledge base does not belong to active tenant organization");
            }
            if (!kb.getCreatedBy().getId().equals(userId)) {
                if (kb.getWorkspace() == null || !workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                        kb.getWorkspace().getId(), userId)) {
                    throw new ForbiddenException("Access denied to knowledge base");
                }
            }
        }

        return new ScopeContext(userId, orgId, workspaceId, knowledgeBaseId);
    }

    static Instant parsePeriodSince(String period) {
        if (period == null || period.isBlank() || "all".equalsIgnoreCase(period.trim())) {
            return null;
        }
        String normalized = period.trim().toLowerCase(Locale.ROOT);
        Instant now = Instant.now();
        return switch (normalized) {
            case "7d" -> now.minus(7, ChronoUnit.DAYS);
            case "30d" -> now.minus(30, ChronoUnit.DAYS);
            case "90d" -> now.minus(90, ChronoUnit.DAYS);
            default -> now.minus(30, ChronoUnit.DAYS);
        };
    }

    private static int clampPageSize(int size) {
        if (size <= 0) {
            return 10;
        }
        return Math.min(size, 100);
    }

    private static UUID requireAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return principal.getUserId();
    }

    private record ScopeContext(UUID userId, UUID orgId, UUID workspaceId, UUID knowledgeBaseId) {
    }
}
