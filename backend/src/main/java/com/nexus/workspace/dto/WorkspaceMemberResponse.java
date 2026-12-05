package com.nexus.workspace.dto;

import com.nexus.workspace.entity.WorkspaceRole;

import java.time.Instant;
import java.util.UUID;

public record WorkspaceMemberResponse(
        UUID id,
        UUID workspaceId,
        UUID userId,
        WorkspaceRole role,
        String roleName,
        MemberUserSummary user,
        Instant joinedAt,
        Instant createdAt
) {
    public record MemberUserSummary(
            UUID id,
            String email,
            String fullName
    ) {
    }
}
