package com.nexus.workspace.dto;

import com.nexus.workspace.entity.WorkspaceRole;
import com.nexus.workspace.entity.WorkspaceStatus;

import java.time.Instant;
import java.util.UUID;

public record WorkspaceResponse(
        UUID id,
        UUID organizationId,
        String name,
        String slug,
        String description,
        WorkspaceStatus status,
        boolean isActive,
        WorkspaceRole currentUserRole,
        UUID createdBy,
        Instant createdAt,
        Instant updatedAt
) {
}
