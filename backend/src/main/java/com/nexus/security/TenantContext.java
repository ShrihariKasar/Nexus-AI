package com.nexus.security;

import java.util.UUID;

/**
 * ThreadLocal context holding tenant isolation parameters (active workspace ID and user ID)
 * for the current execution thread.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_WORKSPACE = new ThreadLocal<>();
    private static final ThreadLocal<UUID> CURRENT_USER = new ThreadLocal<>();

    private TenantContext() {}

    public static void setCurrentWorkspaceId(UUID workspaceId) {
        CURRENT_WORKSPACE.set(workspaceId);
    }

    public static UUID getCurrentWorkspaceId() {
        return CURRENT_WORKSPACE.get();
    }

    public static void setCurrentUserId(UUID userId) {
        CURRENT_USER.set(userId);
    }

    public static UUID getCurrentUserId() {
        return CURRENT_USER.get();
    }

    public static void clear() {
        CURRENT_WORKSPACE.remove();
        CURRENT_USER.remove();
    }
}
