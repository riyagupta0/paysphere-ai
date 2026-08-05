package com.payflow.auth;

import com.payflow.auth.dto.AuthDtos.LoginRequest;
import com.payflow.auth.dto.AuthDtos.TokenResponse;
import com.payflow.auth.dto.AuthDtos.UserProfile;
import com.payflow.auth.jwt.JwtService;
import com.payflow.iam.domain.User;
import com.payflow.iam.repository.UserRepository;
import java.time.Instant;
import java.util.ArrayList;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication use cases: login (with lockout), refresh (rotation) and logout
 * (revocation). Passwords are verified with the configured encoder and never logged.
 */
@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        User user = userRepository.findByEmailIgnoreCase(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));

        if (user.isLocked()) {
            throw new LockedException("Account is temporarily locked");
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedAttempt(user);
            throw new BadCredentialsException("Invalid credentials");
        }

        if (!isEnabled(user)) {
            throw new DisabledException("Account is disabled");
        }

        // Success: reset counters and issue tokens.
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        String access = issueAccessToken(user);
        String refresh = refreshTokenService.issue(user).plaintext();
        return buildResponse(user, access, refresh);
    }

    @Transactional
    public TokenResponse refresh(String presentedRefreshToken) {
        var result = refreshTokenService.rotate(presentedRefreshToken);
        User user = result.user();
        if (!isEnabled(user) || user.isLocked()) {
            throw new DisabledException("Account is not active");
        }
        String access = issueAccessToken(user);
        return buildResponse(user, access, result.newRefreshToken());
    }

    @Transactional
    public void logout(String presentedRefreshToken) {
        refreshTokenService.revoke(presentedRefreshToken);
    }

    private void registerFailedAttempt(User user) {
        int attempts = user.getFailedLoginAttempts() + 1;
        user.setFailedLoginAttempts(attempts);
        if (attempts >= MAX_FAILED_ATTEMPTS) {
            user.setLockedUntil(Instant.now().plusSeconds(LOCK_MINUTES * 60));
        }
        userRepository.save(user);
    }

    private boolean isEnabled(User user) {
        return user.getStatus() != com.payflow.iam.domain.UserStatus.DISABLED;
    }

    private String issueAccessToken(User user) {
        return jwtService.generateAccessToken(
                user.getId(), user.getEmail(), new ArrayList<>(user.permissionCodes()));
    }

    private TokenResponse buildResponse(User user, String access, String refresh) {
        UserProfile profile = new UserProfile(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getLocale(),
                new ArrayList<>(user.roleCodes()),
                new ArrayList<>(user.permissionCodes()));
        return new TokenResponse(access, refresh, "Bearer", jwtService.accessExpirySeconds(), profile);
    }

    /** Load the current user's profile (used by GET /auth/me). */
    @Transactional(readOnly = true)
    public UserProfile currentProfile(java.util.UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
        return new UserProfile(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getLocale(),
                new ArrayList<>(user.roleCodes()),
                new ArrayList<>(user.permissionCodes()));
    }
}
