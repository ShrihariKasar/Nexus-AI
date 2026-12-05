package com.nexus.chat.service;

import com.nexus.chat.config.RagProperties;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.embedding.service.EmbeddingService;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.embedding.service.VectorStoreService.SemanticSearchHit;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.entity.KnowledgeBaseStatus;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.TenantContext;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class RagRetrievalService {

    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final KnowledgeBaseRepository knowledgeBaseRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final RagProperties ragProperties;

    public RagRetrievalService(
            EmbeddingService embeddingService,
            VectorStoreService vectorStoreService,
            KnowledgeBaseRepository knowledgeBaseRepository,
            OrganizationMemberRepository organizationMemberRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            RagProperties ragProperties
    ) {
        this.embeddingService = embeddingService;
        this.vectorStoreService = vectorStoreService;
        this.knowledgeBaseRepository = knowledgeBaseRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.ragProperties = ragProperties;
    }

    @Transactional(readOnly = true)
    public List<SemanticSearchHit> retrieve(UUID userId, UUID knowledgeBaseId, String query) {
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);

        if (knowledgeBaseId != null) {
            requireAuthorizedKnowledgeBase(knowledgeBaseId, userId, tenantOrgId);
        } else if (tenantOrgId != null && !organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of active tenant organization");
        }

        float[] queryVector = embeddingService.embedQuery(query);
        return vectorStoreService.searchSimilar(
                queryVector,
                userId,
                tenantOrgId,
                knowledgeBaseId,
                ragProperties.topK(),
                ragProperties.similarityThreshold()
        );
    }

    @Transactional(readOnly = true)
    public KnowledgeBase requireAuthorizedKnowledgeBase(UUID knowledgeBaseId, UUID userId, UUID tenantOrgId) {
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
        return kb;
    }
}
