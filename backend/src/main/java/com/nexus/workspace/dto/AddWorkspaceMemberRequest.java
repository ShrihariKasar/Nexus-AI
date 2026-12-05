package com.nexus.workspace.dto;

import com.nexus.workspace.entity.WorkspaceRole;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddWorkspaceMemberRequest(
        @NotNull(message = "User ID is required")
        UUID userId,

        @NotNull(message = "Workspace role is required")
        WorkspaceRole role
) {
}
