package com.payflow.auth;

import com.payflow.auth.domain.RefreshToken;
import com.payflow.auth.jwt.JwtProperties;
import com.payflow.auth.repository.RefreshTokenRepository;
import com.payflow.common.util.HashUtil;
import com.payflow.iam.domain.User;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Issues, rotates and revokes refresh tokens. Tokens are opaque random strings
 * stored only as SHA-256 digests. Rotation is single-use: presenting a token mints a
 * new one and revokes the old; presenting an already-used/revoked token is treated as
 * a breach and revokes the whole chain for that user.
 */
@Service
public class RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final JwtProperties jwtProperties;
    private final SecureRandom random = new SecureRandom();

    public RefreshTokenService(RefreshTokenRepository repository, JwtProperties jwtProperties) {
        this.repository = repository;
        this.jwtProperties = jwtProperties;
    }

    /** Result of issuing a token: the plaintext (returned to client) + stored entity. */
    public record Issued(String plaintext, RefreshToken entity) {}

    @Transactional
    public Issued issue(User user, UUID organizationId) {
        String plaintext = generateToken();
        RefreshToken token = new RefreshToken();
        token.setUser(user);
        token.setTokenHash(HashUtil.sha256Hex(plaintext));
        token.setExpiresAt(Instant.now().plusSeconds(jwtProperties.refreshExpirySeconds()));
        token.setSelectedOrgId(organizationId);
        repository.save(token);
        return new Issued(plaintext, token);
    }

    /** Validate + rotate, preserving the session's organization. */
    @Transactional
    public RotationResult rotate(String presentedToken) {
        RefreshToken existing = repository.findByTokenHash(HashUtil.sha256Hex(presentedToken))
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (!existing.isActive()) {
            // Reuse of a revoked/expired token → revoke the whole chain defensively.
            repository.revokeAllForUser(existing.getUser());
            throw new BadCredentialsException("Refresh token is no longer valid");
        }

        User user = existing.getUser();
        UUID orgId = existing.getSelectedOrgId();
        Issued next = issue(user, orgId);
        existing.setRevoked(true);
        existing.setReplacedBy(next.entity().getId());
        repository.save(existing);
        return new RotationResult(user, next.plaintext(), orgId);
    }

    public record RotationResult(User user, String newRefreshToken, UUID organizationId) {}

    /** Revoke every active session for a user (used when switching organizations). */
    @Transactional
    public void revokeAll(User user) {
        repository.revokeAllForUser(user);
    }

    @Transactional
    public void revoke(String presentedToken) {
        repository.findByTokenHash(HashUtil.sha256Hex(presentedToken))
                .ifPresent(t -> {
                    t.setRevoked(true);
                    repository.save(t);
                });
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
