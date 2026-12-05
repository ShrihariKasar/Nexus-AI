package com.nexus.team.service;

import com.nexus.common.exception.BusinessException;
import com.nexus.common.exception.ConflictException;
import com.nexus.common.exception.ForbiddenException;
import com.nexus.common.exception.ResourceNotFoundException;
import com.nexus.common.exception.UnauthorizedException;
import com.nexus.organization.entity.MembershipStatus;
import com.nexus.organization.entity.Organization;
import com.nexus.organization.entity.OrganizationMember;
import com.nexus.organization.repository.OrganizationMemberRepository;
import com.nexus.organization.repository.OrganizationRepository;
import com.nexus.security.NexusUserPrincipal;
import com.nexus.security.TenantContext;
import com.nexus.team.dto.TeamDto;
import com.nexus.user.entity.Role;
import com.nexus.user.entity.RoleScope;
import com.nexus.user.entity.User;
import com.nexus.user.repository.RoleRepository;
import com.nexus.user.repository.UserRepository;
import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.entity.WorkspaceMember;
import com.nexus.workspace.entity.WorkspaceRole;
import com.nexus.workspace.entity.WorkspaceStatus;
import com.nexus.workspace.repository.WorkspaceMemberRepository;
import com.nexus.workspace.repository.WorkspaceRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class TeamService {

    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final WorkspaceRepository workspaceRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final RoleRepository roleRepository;
    private final UserRepository userRepository;

    public TeamService(
            WorkspaceMemberRepository workspaceMemberRepository,
            WorkspaceRepository workspaceRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository organizationMemberRepository,
            RoleRepository roleRepository,
            UserRepository userRepository
    ) {
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.workspaceRepository = workspaceRepository;
        this.organizationRepository = organizationRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public List<TeamDto.TeamMemberResponse> getMembers(UUID requestedWorkspaceId) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMember caller = resolveOrProvisionWorkspaceMembership(currentUser, requestedWorkspaceId);

        UUID workspaceId = caller.getWorkspace().getId();
        return workspaceMemberRepository.findAllByWorkspaceIdWithUser(workspaceId)
                .stream()
                .map(TeamService::toResponse)
                .toList();
    }

    @Transactional
    public TeamDto.TeamMemberResponse inviteMember(
            UUID requestedWorkspaceId,
            TeamDto.InviteMemberRequest request
    ) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMember caller = resolveOrProvisionWorkspaceMembership(currentUser, requestedWorkspaceId);

        if (!caller.getRole().canManageMembers()) {
            throw new ForbiddenException("Only workspace owners or admins can invite members");
        }

        WorkspaceRole targetRole = parseAssignableRole(request.role());
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        User invitee = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BusinessException(
                        "No registered account found for " + normalizedEmail + ". Ask them to sign up first."
                ));

        if (invitee.getId().equals(currentUser.getId())) {
            throw new ConflictException("You are already the workspace owner");
        }

        Workspace workspace = caller.getWorkspace();
        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspace.getId(), invitee.getId())) {
            throw new ConflictException("User is already a member of this workspace");
        }

        ensureOrganizationMembership(workspace.getOrganization(), invitee, "ORG_MEMBER", "Organization member");

        WorkspaceMember saved = workspaceMemberRepository.save(
                new WorkspaceMember(workspace, invitee, targetRole)
        );
        return toResponse(saved);
    }

    @Transactional
    public TeamDto.TeamMemberResponse updateMemberRole(
            UUID requestedWorkspaceId,
            UUID memberId,
            TeamDto.UpdateRoleRequest request
    ) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMember caller = resolveWorkspaceMembership(currentUser.getId(), requestedWorkspaceId)
                .orElseThrow(() -> new ForbiddenException("Workspace membership required"));

        if (!caller.getRole().canManageMembers()) {
            throw new ForbiddenException("Only workspace owners or admins can update roles");
        }

        WorkspaceMember target = workspaceMemberRepository.findById(memberId)
                .filter(m -> m.getWorkspace().getId().equals(caller.getWorkspace().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("TeamMember", memberId));

        if (target.getRole() == WorkspaceRole.OWNER) {
            throw new ForbiddenException("Workspace owner role cannot be modified");
        }

        WorkspaceRole newRole = parseAssignableRole(request.role());
        target.changeRole(newRole);
        target = workspaceMemberRepository.save(target);
        return toResponse(target);
    }

    @Transactional
    public void removeMember(UUID requestedWorkspaceId, UUID memberId) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMember caller = resolveWorkspaceMembership(currentUser.getId(), requestedWorkspaceId)
                .orElseThrow(() -> new ForbiddenException("Workspace membership required"));

        if (!caller.getRole().canManageMembers()) {
            throw new ForbiddenException("Only workspace owners or admins can remove members");
        }

        WorkspaceMember target = workspaceMemberRepository.findById(memberId)
                .filter(m -> m.getWorkspace().getId().equals(caller.getWorkspace().getId()))
                .orElseThrow(() -> new ResourceNotFoundException("TeamMember", memberId));

        if (target.getRole() == WorkspaceRole.OWNER) {
            throw new ForbiddenException("Workspace owner cannot be removed");
        }

        workspaceMemberRepository.delete(target);
    }

    private Optional<WorkspaceMember> resolveWorkspaceMembership(UUID userId, UUID requestedWorkspaceId) {
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (requestedWorkspaceId != null) {
            WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(requestedWorkspaceId, userId)
                    .orElseThrow(() -> new ForbiddenException("Access denied to workspace"));
            if (tenantOrgId != null && !member.getWorkspace().getOrganization().getId().equals(tenantOrgId)) {
                throw new ForbiddenException("Workspace does not belong to active tenant organization");
            }
            return Optional.of(member);
        }

        List<WorkspaceMember> memberships = tenantOrgId != null
                ? workspaceMemberRepository.findAccessibleMembershipsByOrganization(
                        userId, tenantOrgId, WorkspaceStatus.ACTIVE)
                : workspaceMemberRepository.findAccessibleMemberships(userId, WorkspaceStatus.ACTIVE);

        return memberships.stream().findFirst();
    }

    private WorkspaceMember resolveOrProvisionWorkspaceMembership(User currentUser, UUID requestedWorkspaceId) {
        return resolveWorkspaceMembership(currentUser.getId(), requestedWorkspaceId)
                .orElseGet(() -> provisionDefaultWorkspace(currentUser));
    }

    private WorkspaceMember provisionDefaultWorkspace(User currentUser) {
        Organization organization = resolveOrCreatePersonalOrganization(currentUser);
        String slugBase = "default-" + currentUser.getId().toString().substring(0, 8);
        String slug = workspaceRepository.existsByOrganizationIdAndSlug(organization.getId(), slugBase)
                ? slugBase + "-" + UUID.randomUUID().toString().substring(0, 4)
                : slugBase;

        Workspace workspace = workspaceRepository.save(new Workspace(
                organization,
                "Default Workspace",
                "Default team workspace",
                slug,
                currentUser
        ));
        return workspaceMemberRepository.save(
                new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER)
        );
    }

    private Organization resolveOrCreatePersonalOrganization(User currentUser) {
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (tenantOrgId != null) {
            return organizationRepository.findById(tenantOrgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Organization", tenantOrgId));
        }

        List<OrganizationMember> existing = organizationMemberRepository
                .findAllByUserIdAndStatus(currentUser.getId(), MembershipStatus.ACTIVE);
        if (!existing.isEmpty()) {
            return existing.get(0).getOrganization();
        }

        String displayName = (currentUser.getFullName() != null && !currentUser.getFullName().isBlank())
                ? currentUser.getFullName().trim() + "'s Organization"
                : "Personal Organization";
        String orgSlug = "org-" + currentUser.getId().toString().substring(0, 8);
        Organization organization = organizationRepository.save(
                new Organization(displayName, orgSlug, currentUser)
        );
        ensureOrganizationMembership(organization, currentUser, "ORG_OWNER", "Organization owner");
        return organization;
    }

    private void ensureOrganizationMembership(
            Organization organization,
            User user,
            String preferredRoleName,
            String roleDescription
    ) {
        if (organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                organization.getId(), user.getId(), MembershipStatus.ACTIVE)) {
            return;
        }
        Role role = roleRepository.findByName(preferredRoleName)
                .or(() -> roleRepository.findAllByScope(RoleScope.ORGANIZATION).stream().findFirst())
                .orElseGet(() -> roleRepository.save(
                        new Role(preferredRoleName, RoleScope.ORGANIZATION, roleDescription)
                ));
        organizationMemberRepository.save(
                new OrganizationMember(organization, user, role, MembershipStatus.ACTIVE)
        );
    }

    private static WorkspaceRole parseAssignableRole(String rawRole) {
        try {
            WorkspaceRole role = WorkspaceRole.valueOf(rawRole.trim().toUpperCase(Locale.ROOT));
            if (role == WorkspaceRole.OWNER) {
                throw new BusinessException("Cannot assign OWNER role directly");
            }
            return role;
        } catch (IllegalArgumentException ex) {
            throw new BusinessException("Unsupported role: " + rawRole);
        }
    }

    private User requireAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof NexusUserPrincipal principal)) {
            throw new UnauthorizedException("Authentication required");
        }
        return userRepository.findById(principal.getUserId())
                .orElseThrow(() -> new UnauthorizedException("Authenticated user not found"));
    }

    private static TeamDto.TeamMemberResponse toResponse(WorkspaceMember m) {
        return new TeamDto.TeamMemberResponse(
                m.getId(),
                m.getUser().getFullName(),
                m.getUser().getEmail(),
                m.getRole().name(),
                m.getJoinedAt(),
                null
        );
    }
}
