package com.payflow.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Binds {@code app.jwt.*} configuration. */
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        long accessExpirySeconds,
        long refreshExpirySeconds,
        String issuer) {
}
