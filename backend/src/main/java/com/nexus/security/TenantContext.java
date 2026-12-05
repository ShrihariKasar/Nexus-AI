package com.nexus.security;

import java.util.Optional;
import java.util.UUID;

public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT_ORGANIZATION = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void setOrganizationId(UUID organizationId) {
        if (organizationId == null) {
            CURRENT_ORGANIZATION.remove();
        } else {
            CURRENT_ORGANIZATION.set(organizationId);
        }
    }

    public static Optional<UUID> getOrganizationId() {
        return Optional.ofNullable(CURRENT_ORGANIZATION.get());
    }

    public static void clear() {
        CURRENT_ORGANIZATION.remove();
    }
}
