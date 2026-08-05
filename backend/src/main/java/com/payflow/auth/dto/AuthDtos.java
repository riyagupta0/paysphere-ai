package com.payflow.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;

/** Request/response payloads for the auth endpoints. */
public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record LogoutRequest(@NotBlank String refreshToken) {}

    /** Tokens + the authenticated user's profile. */
    public record TokenResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInSeconds,
            UserProfile user) {}

    public record OrgRef(UUID id, String name) {}

    public record UserProfile(
            UUID id,
            String email,
            String firstName,
            String lastName,
            String locale,
            UUID organizationId,
            String organizationName,
            List<OrgRef> organizations,
            List<String> roles,
            List<String> permissions) {}
}
