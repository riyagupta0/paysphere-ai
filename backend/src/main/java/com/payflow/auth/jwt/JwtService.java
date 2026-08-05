package com.payflow.auth.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;

/** Issues and validates HS256 JWT access tokens. */
@Service
public class JwtService {

    private final JwtProperties props;
    private final SecretKey key;

    public JwtService(JwtProperties props) {
        this.props = props;
        this.key = Keys.hmacShaKeyFor(props.secret().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Build a signed access token carrying the user's id, email, active organization
     * (nullable) and permission codes.
     */
    public String generateAccessToken(UUID userId, String email, UUID organizationId,
                                      List<String> permissions) {
        Instant now = Instant.now();
        var builder = Jwts.builder()
                .issuer(props.issuer())
                .subject(userId.toString())
                .claim("email", email)
                .claim("perms", permissions)
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plusSeconds(props.accessExpirySeconds())))
                .signWith(key);
        if (organizationId != null) {
            builder.claim("org", organizationId.toString());
        }
        return builder.compact();
    }

    /** Parse and validate a token; throws if invalid/expired. */
    public Claims parse(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .requireIssuer(props.issuer())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long accessExpirySeconds() {
        return props.accessExpirySeconds();
    }
}
