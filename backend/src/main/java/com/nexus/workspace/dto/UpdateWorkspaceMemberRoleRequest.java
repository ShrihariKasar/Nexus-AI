package com.nexus.workspace.dto;

import com.nexus.workspace.entity.WorkspaceRole;
import jakarta.validation.constraints.NotNull;

public record UpdateWorkspaceMemberRoleRequest(
        @NotNull(message = "Workspace role is required")
        WorkspaceRole role
) {
}
