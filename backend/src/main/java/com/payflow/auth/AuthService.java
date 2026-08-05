package com.payflow.auth;

import com.payflow.auth.dto.AuthDtos.LoginRequest;
import com.payflow.auth.dto.AuthDtos.OrgRef;
import com.payflow.auth.dto.AuthDtos.TokenResponse;
import com.payflow.auth.dto.AuthDtos.UserProfile;
import com.payflow.auth.jwt.JwtService;
import com.payflow.iam.domain.User;
import com.payflow.iam.repository.UserRepository;
import com.payflow.organization.domain.MembershipStatus;
import com.payflow.organization.domain.Organization;
import com.payflow.organization.domain.OrganizationMember;
import com.payflow.organization.repository.OrganizationMemberRepository;
import com.payflow.organization.repository.OrganizationRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authentication use cases: login (with lockout), refresh (rotation), logout and
 * organization switching. The active tenant is resolved from the user's memberships
 * and embedded as a signed claim — it is never accepted from client input.
 */
@Service
public class AuthService {

    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final long LOCK_MINUTES = 15;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final OrganizationMemberRepository memberRepository;
    private final OrganizationRepository organizationRepository;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenService refreshTokenService,
                       OrganizationMemberRepository memberRepository,
                       OrganizationRepository organizationRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.memberRepository = memberRepository;
        this.organizationRepository = organizationRepository;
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

        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        return issueTokensFor(user, resolveDefaultOrg(user.getId()));
    }

    @Transactional
    public TokenResponse refresh(String presentedRefreshToken) {
        var result = refreshTokenService.rotate(presentedRefreshToken);
        User user = result.user();
        if (!isEnabled(user) || user.isLocked()) {
            throw new DisabledException("Account is not active");
        }
        String access = jwtService.generateAccessToken(
                user.getId(), user.getEmail(), result.organizationId(),
                new ArrayList<>(user.permissionCodes()));
        return buildResponse(user, access, result.newRefreshToken(), result.organizationId());
    }

    @Transactional
    public void logout(String presentedRefreshToken) {
        refreshTokenService.revoke(presentedRefreshToken);
    }

    /** Switch the active organization; the caller must be an active member of the target. */
    @Transactional
    public TokenResponse switchOrganization(UUID userId, UUID targetOrgId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
        OrganizationMember membership = memberRepository
                .findByOrganizationIdAndUserId(targetOrgId, userId)
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .orElseThrow(() -> new AccessDeniedException("Not a member of this organization"));
        // Invalidate existing sessions, then issue a session scoped to the new tenant.
        refreshTokenService.revokeAll(user);
        return issueTokensFor(user, membership.getOrganizationId());
    }

    /** Issue an access + refresh token pair scoped to the given organization. */
    @Transactional
    public TokenResponse issueTokensFor(User user, UUID organizationId) {
        String access = jwtService.generateAccessToken(
                user.getId(), user.getEmail(), organizationId,
                new ArrayList<>(user.permissionCodes()));
        String refresh = refreshTokenService.issue(user, organizationId).plaintext();
        return buildResponse(user, access, refresh, organizationId);
    }

    @Transactional(readOnly = true)
    public UserProfile currentProfile(UUID userId, UUID activeOrgId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadCredentialsException("Unknown user"));
        return buildProfile(user, activeOrgId);
    }

    private UUID resolveDefaultOrg(UUID userId) {
        return memberRepository.findByUserId(userId).stream()
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .map(OrganizationMember::getOrganizationId)
                .findFirst()
                .orElse(null);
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

    private TokenResponse buildResponse(User user, String access, String refresh, UUID activeOrgId) {
        return new TokenResponse(access, refresh, "Bearer",
                jwtService.accessExpirySeconds(), buildProfile(user, activeOrgId));
    }

    private UserProfile buildProfile(User user, UUID activeOrgId) {
        List<OrganizationMember> memberships = memberRepository.findByUserId(user.getId()).stream()
                .filter(m -> m.getStatus() == MembershipStatus.ACTIVE)
                .toList();
        List<UUID> orgIds = memberships.stream().map(OrganizationMember::getOrganizationId).toList();
        Map<UUID, String> names = organizationRepository.findAllById(orgIds).stream()
                .collect(Collectors.toMap(Organization::getId, Organization::getName, (a, b) -> a));
        List<OrgRef> orgs = orgIds.stream()
                .map(id -> new OrgRef(id, names.getOrDefault(id, "")))
                .collect(Collectors.toList());

        return new UserProfile(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
                user.getLocale(),
                activeOrgId,
                activeOrgId == null ? null : names.get(activeOrgId),
                orgs,
                new ArrayList<>(user.roleCodes()),
                new ArrayList<>(user.permissionCodes()));
    }
}
