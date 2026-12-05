package com.nexus.search.service;

import com.nexus.common.exception.ForbiddenException;
import com.nexus.embedding.service.EmbeddingService;
import com.nexus.embedding.service.VectorStoreService;
import com.nexus.knowledgebase.entity.KnowledgeBase;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.search.dto.SemanticSearchDto;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SemanticSearchServiceTest {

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
    @Mock
    private UserRepository userRepository;

    private SemanticSearchService searchService;
    private UUID userId;
    private UUID orgId;
    private User currentUser;

    @BeforeEach
    void setUp() {
        searchService = new SemanticSearchService(
                embeddingService,
                vectorStoreService,
                knowledgeBaseRepository,
                organizationMemberRepository,
                workspaceMemberRepository,
                userRepository
        );
        userId = UUID.randomUUID();
        orgId = UUID.randomUUID();
        currentUser = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(currentUser, "id", userId);

        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "alex@nexus.ai", "hash", null, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void searchRejectsCrossTenantKnowledgeBaseAccess() {
        UUID otherOrgId = UUID.randomUUID();
        TenantContext.setOrganizationId(orgId);

        Organization otherOrg = new Organization("Other Org", "other-org", currentUser);
        ReflectionTestUtils.setField(otherOrg, "id", otherOrgId);
        KnowledgeBase foreignKb = new KnowledgeBase(otherOrg, null, "Foreign KB", null, currentUser);
        UUID kbId = UUID.randomUUID();
        ReflectionTestUtils.setField(foreignKb, "id", kbId);

        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(foreignKb));

        assertThatThrownBy(() -> searchService.search(new SemanticSearchDto.Request("policy", kbId, 5, null)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("active tenant organization");

        verify(embeddingService, never()).embedQuery(any());
        verify(vectorStoreService, never()).searchSimilar(any(), any(), any(), any(), anyInt(), anyDouble());
    }

    @Test
    void searchRejectsUnauthorizedUserNotMemberOfKnowledgeBaseWorkspace() {
        User owner = new User("owner@nexus.ai", "hash", "Owner", null);
        ReflectionTestUtils.setField(owner, "id", UUID.randomUUID());
        KnowledgeBase privateKb = new KnowledgeBase(null, null, "Private KB", null, owner);
        UUID kbId = UUID.randomUUID();
        ReflectionTestUtils.setField(privateKb, "id", kbId);

        when(knowledgeBaseRepository.findById(kbId)).thenReturn(Optional.of(privateKb));

        assertThatThrownBy(() -> searchService.search(new SemanticSearchDto.Request("secret", kbId, 5, null)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    void searchDelegatesWithTenantContextAndAuthenticatedUserId() {
        TenantContext.setOrganizationId(orgId);
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                orgId, userId, MembershipStatus.ACTIVE)).thenReturn(true);
        when(embeddingService.embedQuery("rag architecture")).thenReturn(new float[]{0.2f, 0.8f});
        UUID docId = UUID.randomUUID();
        UUID chunkId = UUID.randomUUID();
        UUID kbId = UUID.randomUUID();
        when(vectorStoreService.searchSimilar(any(), eq(userId), eq(orgId), eq(null), eq(5), eq(0.4d)))
                .thenReturn(List.of(new VectorStoreService.SemanticSearchHit(
                        docId, "arch.pdf", chunkId, "pgvector cosine search", 2, 0.91d, kbId
                )));

        List<SemanticSearchDto.ResultItem> results = searchService.search(
                new SemanticSearchDto.Request("rag architecture", null, null, 0.4d)
        );

        assertThat(results).hasSize(1);
        assertThat(results.get(0).documentName()).isEqualTo("arch.pdf");
        assertThat(results.get(0).similarityScore()).isEqualTo(0.91d);
    }
}
