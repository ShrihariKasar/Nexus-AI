package com.nexus.search.service;

import com.nexus.analytics.entity.AnalyticsEventStatus;
import com.nexus.analytics.entity.AnalyticsEventType;
import com.nexus.analytics.service.AnalyticsEventService;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.common.util.CorrelationIdUtil;
import com.nexus.embedding.service.EmbeddingService;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.search.dto.SemanticSearchDto;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class SemanticSearchService {

    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;
    private AnalyticsEventService analyticsEventService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    public void setAnalyticsEventService(AnalyticsEventService analyticsEventService) {
        this.analyticsEventService = analyticsEventService;
    }

    public SemanticSearchService(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService,
            KnowledgeBaseRepository knowledgeBaseRepository,
            OrganizationMemberRepository organizationMemberRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            UserRepository userRepository
    ) {
        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<SemanticSearchDto.ResultItem> search(SemanticSearchDto.Request request) {
        User currentUser = requireAuthenticatedUser();
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);

        if (request.knowledgeBaseId() != null) {
            requireAuthorizedKnowledgeBase(request.knowledgeBaseId(), currentUser.getId(), tenantOrgId);
        } else if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, currentUser.getId(), MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }

        long startNanos = System.nanoTime();
        float[] queryVector = embeddingService.embedQuery(request.query().trim());

        List<SemanticSearchHit> hits = vectorStoreService.searchSimilar(
                queryVector,
                currentUser.getId(),
                tenantOrgId,
                request.knowledgeBaseId(),
                request.effectiveTopK(),
                request.effectiveSimilarityThreshold()
        );
        long durationMs = (System.nanoTime() - startNanos) / 1_000_000L;

        if (analyticsEventService != null) {
            AnalyticsEventType type = hits.isEmpty()
                    ? AnalyticsEventType.SEARCH_NO_RESULTS
                    : AnalyticsEventType.SEARCH_EXECUTED;
            analyticsEventService.record(
                    tenantOrgId,
                    null,
                    request.knowledgeBaseId(),
                    currentUser.getId(),
                    type,
                    AnalyticsEventStatus.SUCCESS,
                    durationMs,
                    hits.size(),
                    CorrelationIdUtil.currentOrNone(),
                    null
            );
        }

        return hits.stream()
                .map(hit -> new SemanticSearchDto.ResultItem(
                        hit.documentId(),
                        hit.documentName(),
                        hit.chunkId(),
                        hit.excerpt(),
                        hit.pageNumber(),
                        hit.similarityScore(),
                        hit.knowledgeBaseId()
                ))
                .toList();
    }

    private void requireAuthorizedKnowledgeBase(UUID knowledgeBaseId, UUID userId, UUID tenantOrgId) {
        KnowledgeBase kb = knowledgeBaseRepository.findById(knowledgeBaseId)
                .filter(k -> k.getStatus() == KnowledgeBaseStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("KnowledgeBase", knowledgeBaseId));

        if (kb.getOrganization() != null) {
            UUID kbOrgId = kb.getOrganization().getId();
            if (tenantOrgId != null && !kbOrgId.equals(tenantOrgId)) {
                throw new ForbiddenException("Resource does not belong to active tenant organization");
            }
            if (!organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                    kbOrgId, userId, MembershipStatus.ACTIVE)) {
                throw new ForbiddenException("User is not an active member of resource organization");
            }
        } else if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }

        if (!kb.getCreatedBy().getId().equals(userId)) {
            if (kb.getWorkspace() == null || !workspaceMemberRepository.existsByWorkspaceIdAndUserId(
                    kb.getWorkspace().getId(), userId)) {
                throw new ForbiddenException("Access denied to knowledge base");
            }
        }
    }

    private User requireAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        User user = userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
        if (!user.isActive()) {
            throw new UnauthorizedException("User account is not active");
        }
        return user;
    }
}
