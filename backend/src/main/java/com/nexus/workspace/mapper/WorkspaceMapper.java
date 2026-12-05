package com.nexus.workspace.mapper;

import com.nexus.workspace.dto.WorkspaceMemberResponse;
import com.nexus.workspace.dto.WorkspaceResponse;
import com.nexus.workspace.entity.Workspace;
import com.nexus.workspace.entity.WorkspaceMember;
import com.nexus.workspace.entity.WorkspaceRole;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class WorkspaceMapper {

    public WorkspaceResponse toWorkspaceResponse(Workspace workspace, WorkspaceRole currentUserRole) {
        UUID createdById = workspace.getCreatedBy() != null ? workspace.getCreatedBy().getId() : null;
        return new WorkspaceResponse(
                workspace.getId(),
                workspace.getOrganization().getId(),
                workspace.getName(),
                workspace.getSlug(),
                workspace.getDescription(),
                workspace.getStatus(),
                workspace.isActive(),
                currentUserRole,
                createdById,
                workspace.getCreatedAt(),
                workspace.getUpdatedAt()
        );
    }

    public WorkspaceMemberResponse toMemberResponse(WorkspaceMember member) {
        var user = member.getUser();
        return new WorkspaceMemberResponse(
                member.getId(),
                member.getWorkspace().getId(),
                user.getId(),
                member.getRole(),
                member.getRole().name(),
                new WorkspaceMemberResponse.MemberUserSummary(
                        user.getId(),
                        user.getEmail(),
                        user.getFullName()
                ),
                member.getJoinedAt(),
                member.getCreatedAt()
        );
    }
}
