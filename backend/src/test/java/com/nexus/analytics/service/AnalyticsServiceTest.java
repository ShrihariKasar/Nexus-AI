package com.nexus.analytics.service;

import com.nexus.analytics.repository.AnalyticsRepository;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.knowledgebase.repository.KnowledgeBaseRepository;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import com.nexus.workspace.repository.WorkspaceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock
    private AnalyticsRepository analyticsRepository;
    @Mock
    private OrganizationMemberRepository organizationMemberRepository;
    @Mock
    private WorkspaceRepository workspaceRepository;
    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;
    @Mock
    private KnowledgeBaseRepository knowledgeBaseRepository;

    private AnalyticsService analyticsService;
    private UUID userId;
    private UUID orgId;
    private User user;

    @BeforeEach
    void setUp() {
        analyticsService = new AnalyticsService(
                analyticsRepository,
                organizationMemberRepository,
                workspaceRepository,
                workspaceMemberRepository,
                knowledgeBaseRepository
        );
        userId = UUID.randomUUID();
        orgId = UUID.randomUUID();
        user = new User("alex@nexus.ai", "hash", "Alex", null);
        ReflectionTestUtils.setField(user, "id", userId);

        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "alex@nexus.ai", "hash", null, true);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities())
        );
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        TenantContext.clear();
    }

    @Test
    void teamAnalyticsRejectsNonAdminOrganizationMember() {
        TenantContext.setOrganizationId(orgId);
        Organization org = new Organization("Acme", "acme", user);
        ReflectionTestUtils.setField(org, "id", orgId);
        Role memberRole = new Role("MEMBER", RoleScope.ORGANIZATION, "Standard member");
        OrganizationMember membership = new OrganizationMember(org, user, memberRole, MembershipStatus.ACTIVE);

        when(organizationMemberRepository.findByOrganizationIdAndUserId(orgId, userId))
                .thenReturn(Optional.of(membership));

        assertThatThrownBy(() -> analyticsService.getTeamAnalytics(0, 10))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("administrator");
    }

    @Test
    void overviewRejectsUnauthorizedWorkspaceFilter() {
        TenantContext.setOrganizationId(orgId);
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                orgId, userId, MembershipStatus.ACTIVE)).thenReturn(true);

        Organization org = new Organization("Acme", "acme", user);
        ReflectionTestUtils.setField(org, "id", orgId);
        UUID wsId = UUID.randomUUID();
        Workspace ws = new Workspace(org, "Eng", null, "eng", user);
        ReflectionTestUtils.setField(ws, "id", wsId);

        when(workspaceRepository.findById(wsId)).thenReturn(Optional.of(ws));
        when(workspaceMemberRepository.existsByWorkspaceIdAndUserId(wsId, userId)).thenReturn(false);

        assertThatThrownBy(() -> analyticsService.getOverview(wsId, null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Access denied to workspace");
    }
}
