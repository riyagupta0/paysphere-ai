package com.payflow.auth;

import java.util.UUID;

/**
 * The authenticated principal derived from a JWT on each request. Available in
 * controllers via {@code @AuthenticationPrincipal AuthPrincipal principal}.
 * {@code organizationId} is the active tenant (may be null for users with no org).
 */
public record AuthPrincipal(UUID id, String email, UUID organizationId) {}
