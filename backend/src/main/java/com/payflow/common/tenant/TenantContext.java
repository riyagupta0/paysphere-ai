package com.payflow.common.tenant;

import com.payflow.common.error.BusinessRuleException;
import java.util.Optional;
import java.util.UUID;

/**
 * Holds the active tenant (organization) for the current request thread.
 *
 * <p>Populated by the JWT authentication filter from the signed {@code org} claim —
 * never from client-supplied input — and cleared at the end of the request. All
 * tenant-scoped repositories/services read the current tenant from here.
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {}

    public static void set(UUID organizationId) {
        CURRENT.set(organizationId);
    }

    public static Optional<UUID> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    /** Returns the active tenant or fails if the request has no organization context. */
    public static UUID require() {
        UUID id = CURRENT.get();
        if (id == null) {
            throw new BusinessRuleException("NO_ACTIVE_ORGANIZATION",
                    "No active organization for this request");
        }
        return id;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
