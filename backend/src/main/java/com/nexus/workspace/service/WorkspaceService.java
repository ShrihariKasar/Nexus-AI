package com.nexus.workspace.service;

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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository organizationMemberRepository;
    private final UserRepository userRepository;
    private final WorkspaceMapper workspaceMapper;

    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            OrganizationRepository organizationRepository,
            OrganizationMemberRepository organizationMemberRepository,
            UserRepository userRepository,
            WorkspaceMapper workspaceMapper
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.organizationRepository = organizationRepository;
        this.organizationMemberRepository = organizationMemberRepository;
        this.userRepository = userRepository;
        this.workspaceMapper = workspaceMapper;
    }

    @Transactional
    public WorkspaceResponse createWorkspace(CreateWorkspaceRequest request) {
        User currentUser = requireAuthenticatedUser();
        Organization organization = resolveAuthorizedOrganization(currentUser.getId(), request.organizationId());

        String normalizedName = request.name().trim();
        String normalizedDescription = request.description() != null ? request.description().trim() : null;
        String slug = resolveUniqueSlug(organization.getId(), normalizedName, request.slug());

        Workspace workspace = new Workspace(organization, normalizedName, normalizedDescription, slug, currentUser);
        workspace = workspaceRepository.save(workspace);

        WorkspaceMember ownerMembership = new WorkspaceMember(workspace, currentUser, WorkspaceRole.OWNER);
        workspaceMemberRepository.save(ownerMembership);

        return workspaceMapper.toWorkspaceResponse(workspace, WorkspaceRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceResponse> getAccessibleWorkspaces() {
        User currentUser = requireAuthenticatedUser();
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);

        if (tenantOrgId != null) {
            requireActiveOrgMembership(tenantOrgId, currentUser.getId());
            return workspaceMemberRepository
                    .findAccessibleMembershipsByOrganization(currentUser.getId(), tenantOrgId, WorkspaceStatus.ACTIVE)
                    .stream()
                    .map(wm -> workspaceMapper.toWorkspaceResponse(wm.getWorkspace(), wm.getRole()))
                    .toList();
        }

        Set<UUID> activeOrgIds = organizationMemberRepository
                .findAllByUserIdAndStatus(currentUser.getId(), MembershipStatus.ACTIVE)
                .stream()
                .map(om -> om.getOrganization().getId())
                .collect(Collectors.toSet());

        if (activeOrgIds.isEmpty()) {
            return List.of();
        }

        return workspaceMemberRepository
                .findAccessibleMemberships(currentUser.getId(), WorkspaceStatus.ACTIVE)
                .stream()
                .filter(wm -> activeOrgIds.contains(wm.getWorkspace().getOrganization().getId()))
                .map(wm -> workspaceMapper.toWorkspaceResponse(wm.getWorkspace(), wm.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspaceById(UUID workspaceId) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        return workspaceMapper.toWorkspaceResponse(ctx.workspace(), ctx.member().getRole());
    }

    @Transactional
    public WorkspaceResponse updateWorkspace(UUID workspaceId, UpdateWorkspaceRequest request) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        requireActiveWorkspace(ctx.workspace());

        if (!ctx.member().getRole().canUpdateWorkspace()) {
            throw new ForbiddenException("Insufficient permissions to update this workspace");
        }

        String normalizedName = request.name().trim();
        String normalizedDescription = request.description() != null ? request.description().trim() : null;
        ctx.workspace().updateDetails(normalizedName, normalizedDescription);
        Workspace saved = workspaceRepository.save(ctx.workspace());

        return workspaceMapper.toWorkspaceResponse(saved, ctx.member().getRole());
    }

    @Transactional
    public void archiveWorkspace(UUID workspaceId) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        requireActiveWorkspace(ctx.workspace());

        if (!ctx.member().getRole().canArchiveWorkspace()) {
            throw new ForbiddenException("Only a workspace OWNER can archive a workspace");
        }

        ctx.workspace().archive();
        workspaceRepository.save(ctx.workspace());
    }

    @Transactional
    public WorkspaceMemberResponse addMember(UUID workspaceId, AddWorkspaceMemberRequest request) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        requireActiveWorkspace(ctx.workspace());

        if (!ctx.member().getRole().canManageMembers()) {
            throw new ForbiddenException("Insufficient permissions to manage workspace members");
        }

        if (request.role() == WorkspaceRole.OWNER && ctx.member().getRole() != WorkspaceRole.OWNER) {
            throw new ForbiddenException("Only a workspace OWNER can assign the OWNER role");
        }

        User targetUser = userRepository.findById(request.userId())
                .orElseThrow(() -> new ResourceNotFoundException("User", request.userId()));

        if (!targetUser.isActive()) {
            throw new BusinessException("Cannot add an inactive user to a workspace");
        }

        UUID orgId = ctx.workspace().getOrganization().getId();
        if (!organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(orgId, targetUser.getId(), MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("Target user is not an active member of the workspace organization");
        }

        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, targetUser.getId())) {
            throw new ConflictException("User is already a member of this workspace");
        }

        WorkspaceMember newMember = new WorkspaceMember(ctx.workspace(), targetUser, request.role());
        newMember = workspaceMemberRepository.save(newMember);
        return workspaceMapper.toMemberResponse(newMember);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceMemberResponse> getMembers(UUID workspaceId) {
        User currentUser = requireAuthenticatedUser();
        requireAuthorizedMembership(workspaceId, currentUser.getId());

        return workspaceMemberRepository.findAllByWorkspaceIdWithUser(workspaceId)
                .stream()
                .map(workspaceMapper::toMemberResponse)
                .toList();
    }

    @Transactional
    public WorkspaceMemberResponse updateMemberRole(UUID workspaceId, UUID targetUserId, UpdateWorkspaceMemberRoleRequest request) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        requireActiveWorkspace(ctx.workspace());

        if (!ctx.member().getRole().canManageMembers()) {
            throw new ForbiddenException("Insufficient permissions to manage workspace members");
        }

        WorkspaceMember targetMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace member", targetUserId));

        if ((targetMember.getRole() == WorkspaceRole.OWNER || request.role() == WorkspaceRole.OWNER)
                && ctx.member().getRole() != WorkspaceRole.OWNER) {
            throw new ForbiddenException("Only a workspace OWNER can modify or assign the OWNER role");
        }

        if (targetMember.getRole() == WorkspaceRole.OWNER && request.role() != WorkspaceRole.OWNER) {
            long ownerCount = workspaceMemberRepository.countByWorkspaceIdAndRole(workspaceId, WorkspaceRole.OWNER);
            if (ownerCount <= 1) {
                throw new BusinessException("Workspace must retain at least one OWNER");
            }
        }

        targetMember.changeRole(request.role());
        targetMember = workspaceMemberRepository.save(targetMember);
        return workspaceMapper.toMemberResponse(targetMember);
    }

    @Transactional
    public void removeMember(UUID workspaceId, UUID targetUserId) {
        User currentUser = requireAuthenticatedUser();
        WorkspaceMembershipContext ctx = requireAuthorizedMembership(workspaceId, currentUser.getId());
        requireActiveWorkspace(ctx.workspace());

        boolean isSelfRemoval = currentUser.getId().equals(targetUserId);
        if (!isSelfRemoval && !ctx.member().getRole().canManageMembers()) {
            throw new ForbiddenException("Insufficient permissions to remove workspace members");
        }

        WorkspaceMember targetMember = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, targetUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace member", targetUserId));

        if (targetMember.getRole() == WorkspaceRole.OWNER) {
            if (!isSelfRemoval && ctx.member().getRole() != WorkspaceRole.OWNER) {
                throw new ForbiddenException("Only a workspace OWNER can remove another OWNER");
            }
            long ownerCount = workspaceMemberRepository.countByWorkspaceIdAndRole(workspaceId, WorkspaceRole.OWNER);
            if (ownerCount <= 1) {
                throw new BusinessException("Cannot remove the last workspace OWNER");
            }
        }

        workspaceMemberRepository.delete(targetMember);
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

    private Organization resolveAuthorizedOrganization(UUID userId, UUID requestedOrgId) {
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);

        UUID targetOrgId;
        if (tenantOrgId != null) {
            if (requestedOrgId != null && !tenantOrgId.equals(requestedOrgId)) {
                throw new ForbiddenException("Requested organization does not match active tenant context");
            }
            targetOrgId = tenantOrgId;
        } else if (requestedOrgId != null) {
            targetOrgId = requestedOrgId;
        } else {
            List<OrganizationMember> memberships = organizationMemberRepository.findAllByUserIdAndStatus(
                    userId, MembershipStatus.ACTIVE
            );
            if (memberships.isEmpty()) {
                throw new ForbiddenException("User does not belong to any active organization");
            }
            targetOrgId = memberships.get(0).getOrganization().getId();
        }

        requireActiveOrgMembership(targetOrgId, userId);

        Organization organization = organizationRepository.findById(targetOrgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", targetOrgId));
        if (!organization.isActive()) {
            throw new ForbiddenException("Organization is not active");
        }
        return organization;
    }

    private void requireActiveOrgMembership(UUID organizationId, UUID userId) {
        if (!organizationMemberRepository.existsByOrganizationIdAndUserIdAndStatus(
                organizationId, userId, MembershipStatus.ACTIVE)) {
            throw new ForbiddenException("User is not an active member of this organization");
        }
    }

    private WorkspaceMembershipContext requireAuthorizedMembership(UUID workspaceId, UUID userId) {
        Workspace workspace = workspaceRepository.findByIdWithOrganization(workspaceId)
                .orElseThrow(() -> new ResourceNotFoundException("Workspace", workspaceId));

        UUID workspaceOrgId = workspace.getOrganization().getId();
        UUID tenantOrgId = TenantContext.getOrganizationId().orElse(null);
        if (tenantOrgId != null && !workspaceOrgId.equals(tenantOrgId)) {
            throw new ForbiddenException("Workspace does not belong to the active organization");
        }

        if (!workspace.getOrganization().isActive()) {
            throw new ForbiddenException("Workspace organization is not active");
        }

        requireActiveOrgMembership(workspaceOrgId, userId);

        WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException("User does not have access to this workspace"));

        return new WorkspaceMembershipContext(workspace, member);
    }

    private static void requireActiveWorkspace(Workspace workspace) {
        if (!workspace.isActive()) {
            throw new BusinessException("Archived workspaces cannot be modified");
        }
    }

    private String resolveUniqueSlug(UUID organizationId, String name, String requestedSlug) {
        if (requestedSlug != null && !requestedSlug.isBlank()) {
            String normalizedSlug = requestedSlug.trim().toLowerCase(Locale.ROOT);
            if (workspaceRepository.existsByOrganizationIdAndSlug(organizationId, normalizedSlug)) {
                throw new ConflictException("A workspace with this slug already exists in the organization");
            }
            return normalizedSlug;
        }

        String baseSlug = slugify(name);
        if (!workspaceRepository.existsByOrganizationIdAndSlug(organizationId, baseSlug)) {
            return baseSlug;
        }

        String candidate = baseSlug + "-" + UUID.randomUUID().toString().substring(0, 6);
        if (workspaceRepository.existsByOrganizationIdAndSlug(organizationId, candidate)) {
            throw new ConflictException("Unable to allocate a unique workspace slug");
        }
        return candidate;
    }

    private static String slugify(String input) {
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "workspace";
        }
        return slug.length() > 110 ? slug.substring(0, 110) : slug;
    }

    private record WorkspaceMembershipContext(Workspace workspace, WorkspaceMember member) {
    }
}
