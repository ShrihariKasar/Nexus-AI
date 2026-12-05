package com.nexus.chat.service;

import com.nexus.chat.config.RagProperties;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.embedding.service.EmbeddingService;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RagRetrievalServiceTest {

    @Mock
    private EmbeddingService embeddingService;
    @Mock
    private VectorStoreService vectorStoreService;
    @Mock
    private KnowledgeBaseRepository knowledgeBaseRepository;
    @Mock
    private OrganizationMemberRepository organizationMemberRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    private RagRetrievalService retrievalService;
    private UUID userId;
    private UUID tenantOrgId;
    private User user;

    @BeforeEach
    void setUp() {
        retrievalService = new RagRetrievalService(
                embeddingService,
                vectorStoreService,
                knowledgeBaseRepository,
                organizationMemberRepository,
                workspaceMemberRepository,
                new RagProperties(5, 0.35d, 10)
        );
        userId = UUID.randomUUID();
        tenantOrgId = UUID.randomUUID();
        user = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(user, "id", userId);
    }

    @AfterEach
    void tearDown() {
        TenantContext.clear();
    }

    @Test
    void rejectsCrossTenantKnowledgeBaseRetrieval() {
        TenantContext.setOrganizationId(tenantOrgId);
        Organization otherOrg = new Organization("Other Org", "other-org", user);
        ReflectionTestUtils.setField(otherOrg, "id", UUID.randomUUID());
        KnowledgeBase foreignKb = new KnowledgeBase(otherOrg, null, "Foreign KB", null, user);
        UUID kbId = UUID.randomUUID();
        ReflectionTestUtils.setField(foreignKb, "id", kbId);

        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(foreignKb));

        assertThatThrownBy(() -> retrievalService.retrieve(userId, kbId, "query"))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("active tenant organization");

        verify(embeddingService, never()).embedQuery(any());
        verify(vectorStoreService, never()).searchSimilar(any(), any(), any(), any(), anyInt(), anyDouble());
    }

    @Test
    void delegatesAuthorizedRetrievalWithTenantContext() {
        TenantContext.setOrganizationId(tenantOrgId);
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                tenantOrgId, userId, MembershipStatus.ACTIVE)).thenReturn(true);
        when(embeddingService.embedQuery("stack push")).thenReturn(new float[]{0.5f, 0.5f});
        when(vectorStoreService.searchSimilar(any(), any(), any(), any(), anyInt(), anyDouble()))
                .thenReturn(List.of());

        retrievalService.retrieve(userId, null, "stack push");

        verify(vectorStoreService).searchSimilar(
                new float[]{0.5f, 0.5f}, userId, tenantOrgId, null, 5, 0.35d
        );
    }
}
