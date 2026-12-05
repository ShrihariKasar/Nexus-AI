package com.nexus.workspace.entity;

public enum WorkspaceRole {
    OWNER,
    ADMIN,
    MEMBER,
    VIEWER;

    public boolean canManageMembers() {
        return this == OWNER || this == ADMIN;
    }

    public boolean canUpdateWorkspace() {
        return this == OWNER || this == ADMIN;
    }

    public boolean canArchiveWorkspace() {
        return this == OWNER;
    }
}
