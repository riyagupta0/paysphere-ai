package com.payflow.auth;

import java.util.UUID;

/**
 * The authenticated principal derived from a JWT on each request. Available in
 * controllers via {@code @AuthenticationPrincipal AuthPrincipal principal}.
 */
public record AuthPrincipal(UUID id, String email) {}
