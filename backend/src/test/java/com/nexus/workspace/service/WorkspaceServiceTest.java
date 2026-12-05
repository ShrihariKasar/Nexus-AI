package com.nexus.workspace.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.organization.repository.OrganizationRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.dto.AddWorkspaceMemberRequest;
import com.nexus.workspace.dto.CreateWorkspaceRequest;
import com.nexus.workspace.dto.UpdateWorkspaceMemberRoleRequest;
import com.nexus.workspace.dto.UpdateWorkspaceRequest;
import com.nexus.workspace.dto.WorkspaceMemberResponse;
import com.nexus.workspace.dto.WorkspaceResponse;
import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.entity.WorkspaceMember;
import com.nexus.workspace.entity.WorkspaceRole;
import com.nexus.workspace.entity.WorkspaceStatus;
import com.nexus.workspace.mapper.WorkspaceMapper;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import com.nexus.workspace.repository.WorkspaceRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkspaceServiceTest {

    @Mock
    private WorkspaceRepository workspaceRepository;

    @Mock
    private WorkspaceMemberRepository workspaceMemberRepository;

    @Mock
    private OrganizationRepository organizationRepository;

    @Mock
    private OrganizationMemberRepository organizationMemberRepository;

    @Mock
    private UserRepository userRepository;

    private WorkspaceService workspaceService;

    private UUID userId;
    private UUID orgId;
    private User currentUser;
    private Organization organization;

    @BeforeEach
    void setUp() {
        workspaceService = new WorkspaceService(
                workspaceRepository,
                workspaceMemberRepository,
                organizationRepository,
                organizationMemberRepository,
                userRepository,
                new WorkspaceMapper()
        );

        userId = UUID.randomUUID();
        orgId = UUID.randomUUID();
        currentUser = new User("alex@nexus.ai", "hashed", "Alex Morgan", null);
        ReflectionTestUtils.setField(currentUser, "id", userId);

        organization = new Organization("Acme Corp", "acme-corp", currentUser);
        ReflectionTestUtils.setField(organization, "id", orgId);

        NexusUserPrincipal principal = new NexusUserPrincipal(userId, "alex@nexus.ai", "hashed", null, true);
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
    void shouldCreateWorkspaceAndAssignCreatorAsOwner() {
        Role orgRole = new Role("ORG_OWNER", RoleScope.ORGANIZATION, "Org owner");
        OrganizationMember orgMember = new OrganizationMember(organization, currentUser, orgRole, MembershipStatus.ACTIVE);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(organizationMemberRepository.findAllByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(List.of(orgMember));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(organizationRepository.findById(orgId)).thenReturn(Optional.of(organization));
        when(workspaceRepository.existsByOrganizationIdAndSlug(orgId, "engineering-kb")).thenReturn(false);
        when(workspaceRepository.save(any(Workspace.class))).thenAnswer(inv -> {
            Workspace ws = inv.getArgument(0);
            ReflectionTestUtils.setField(ws, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(ws, "createdAt", Instant.now());
            ReflectionTestUtils.setField(ws, "updatedAt", Instant.now());
            return ws;
        });

        WorkspaceResponse response = workspaceService.createWorkspace(
                new CreateWorkspaceRequest("Engineering KB", "Internal engineering docs", null, null)
        );

        assertThat(response.name()).isEqualTo("Engineering KB");
        assertThat(response.slug()).isEqualTo("engineering-kb");
        assertThat(response.organizationId()).isEqualTo(orgId);
        assertThat(response.status()).isEqualTo(WorkspaceStatus.ACTIVE);
        assertThat(response.currentUserRole()).isEqualTo(WorkspaceRole.OWNER);

        ArgumentCaptor<WorkspaceMember> memberCaptor = ArgumentCaptor.forClass(WorkspaceMember.class);
        verify(workspaceMemberRepository).save(memberCaptor.capture());
        assertThat(memberCaptor.getValue().getRole()).isEqualTo(WorkspaceRole.OWNER);
        assertThat(memberCaptor.getValue().getUser().getId()).isEqualTo(userId);
    }

    @Test
    void shouldRejectWorkspaceCreationWhenUserHasNoOrganizationMembership() {
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(organizationMemberRepository.findAllByUserIdAndStatus(userId, MembershipStatus.ACTIVE))
                .thenReturn(List.of());

        assertThatThrownBy(() -> workspaceService.createWorkspace(
                new CreateWorkspaceRequest("Engineering KB", null, null, null)
        ))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("active organization");
    }

    @Test
    void shouldReturnWorkspaceDetailsForAuthorizedMember() {
        UUID workspaceId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Product Docs", "product-docs");
        WorkspaceMember member = new WorkspaceMember(workspace, currentUser, WorkspaceRole.MEMBER);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(member));

        WorkspaceResponse response = workspaceService.getWorkspaceById(workspaceId);

        assertThat(response.id()).isEqualTo(workspaceId);
        assertThat(response.name()).isEqualTo("Product Docs");
        assertThat(response.currentUserRole()).isEqualTo(WorkspaceRole.MEMBER);
    }

    @Test
    void shouldDenyWorkspaceAccessWhenUserIsNotWorkspaceMember() {
        UUID workspaceId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Secret Docs", "secret-docs");

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> workspaceService.getWorkspaceById(workspaceId))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void shouldPreventCrossOrganizationWorkspaceAccessWhenTenantContextMismatches() {
        UUID workspaceId = UUID.randomUUID();
        UUID otherOrgId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Acme Docs", "acme-docs");

        TenantContext.setOrganizationId(otherOrgId);
        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));

        assertThatThrownBy(() -> workspaceService.getWorkspaceById(workspaceId))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("active organization");
    }

    @Test
    void shouldUpdateWorkspaceWhenUserIsOwnerOrAdmin() {
        UUID workspaceId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Old Name", "old-name");
        WorkspaceMember adminMember = new WorkspaceMember(workspace, currentUser, WorkspaceRole.ADMIN);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(adminMember));
        when(workspaceRepository.save(workspace)).thenReturn(workspace);

        WorkspaceResponse updated = workspaceService.updateWorkspace(
                workspaceId, new UpdateWorkspaceRequest("New Name", "Updated desc")
        );

        assertThat(updated.name()).isEqualTo("New Name");
        assertThat(updated.description()).isEqualTo("Updated desc");
    }

    @Test
    void shouldArchiveWorkspaceWhenUserIsOwner() {
        UUID workspaceId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "To Archive", "to-archive");
        WorkspaceMember ownerMember = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(ownerMember));

        workspaceService.archiveWorkspace(workspaceId);

        assertThat(workspace.getStatus()).isEqualTo(WorkspaceStatus.ARCHIVED);
        verify(workspaceRepository).save(workspace);
    }

    @Test
    void shouldRejectDuplicateWorkspaceMember() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Team WS", "team-ws");
        WorkspaceMember ownerMember = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);
        User targetUser = new User("bob@nexus.ai", "hashed", "Bob Lee", null);
        ReflectionTestUtils.setField(targetUser, "id", targetUserId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(ownerMember));
        when(userRepository.findById(targetUserId)).thenReturn(Optional.of(targetUser));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, targetUserId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, targetUserId)).thenReturn(true);

        assertThatThrownBy(() -> workspaceService.addMember(
                workspaceId, new AddWorkspaceMemberRequest(targetUserId, WorkspaceRole.MEMBER)
        ))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void shouldEnforceRoleBasedMemberManagementAndPreventLastOwnerDemotion() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Team WS", "team-ws");
        WorkspaceMember memberActor = new WorkspaceMember(workspace, currentUser, WorkspaceRole.MEMBER);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(memberActor));

        assertThatThrownBy(() -> workspaceService.addMember(
                workspaceId, new AddWorkspaceMemberRequest(targetUserId, WorkspaceRole.VIEWER)
        ))
                .isInstanceOf(ForbiddenException.class);

        // Now actor is OWNER trying to demote themselves as the last OWNER
        WorkspaceMember ownerActor = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(ownerActor));
        when(workspaceMemberRepository.countByWorkspaceIdAndRole(workspaceId, WorkspaceRole.OWNER)).thenReturn(1L);

        assertThatThrownBy(() -> workspaceService.updateMemberRole(
                workspaceId, userId, new UpdateWorkspaceMemberRoleRequest(WorkspaceRole.ADMIN)
        ))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("at least one OWNER");
    }

    @Test
    void shouldPreventAddingUserFromDifferentOrganization() {
        UUID workspaceId = UUID.randomUUID();
        UUID outsiderId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Team WS", "team-ws");
        WorkspaceMember ownerActor = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);
        User outsider = new User("outsider@other.com", "hashed", "Outsider", null);
        ReflectionTestUtils.setField(outsider, "id", outsiderId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(ownerActor));
        when(userRepository.findById(outsiderId)).thenReturn(Optional.of(outsider));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, outsiderId, MembershipStatus.ACTIVE))
                .thenReturn(false);

        assertThatThrownBy(() -> workspaceService.addMember(
                workspaceId, new AddWorkspaceMemberRequest(outsiderId, WorkspaceRole.MEMBER)
        ))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("workspace organization");
    }

    @Test
    void shouldAddMemberSuccessfullyWhenAuthorized() {
        UUID workspaceId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        Workspace workspace = createWorkspaceEntity(workspaceId, organization, "Team WS", "team-ws");
        WorkspaceMember ownerActor = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);
        User targetUser = new User("bob@nexus.ai", "hashed", "Bob Lee", null);
        ReflectionTestUtils.setField(targetUser, "id", targetUserId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(currentUser));
        when(workspaceRepository.findByIdWithOrganization(workspaceId)).thenReturn(Optional.of(workspace));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, userId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)).thenReturn(Optional.of(ownerActor));
        when(userRepository.findById(targetUserId)).thenReturn(Optional.of(targetUser));
        when(organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, targetUserId, MembershipStatus.ACTIVE))
                .thenReturn(true);
        when(workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, targetUserId)).thenReturn(false);
        when(workspaceMemberRepository.save(any(WorkspaceMember.class))).thenAnswer(inv -> {
            WorkspaceMember wm = inv.getArgument(0);
            ReflectionTestUtils.setField(wm, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(wm, "joinedAt", Instant.now());
            ReflectionTestUtils.setField(wm, "createdAt", Instant.now());
            return wm;
        });

        WorkspaceMemberResponse response = workspaceService.addMember(
                workspaceId, new AddWorkspaceMemberRequest(targetUserId, WorkspaceRole.ADMIN)
        );

        assertThat(response.userId()).isEqualTo(targetUserId);
        assertThat(response.role()).isEqualTo(WorkspaceRole.ADMIN);
        assertThat(response.user().email()).isEqualTo("bob@nexus.ai");
    }

    private Workspace createWorkspaceEntity(UUID id, Organization org, String name, String slug) {
        Workspace workspace = new Workspace(org, name, "Description", slug, currentUser);
        ReflectionTestUtils.setField(workspace, "id", id);
        ReflectionTestUtils.setField(workspace, "createdAt", Instant.now());
        ReflectionTestUtils.setField(workspace, "updatedAt", Instant.now());
        return workspace;
    }
}
