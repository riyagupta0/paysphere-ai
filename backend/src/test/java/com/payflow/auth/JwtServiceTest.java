package com.payflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.payflow.auth.jwt.JwtProperties;
import com.payflow.auth.jwt.JwtService;
import io.jsonwebtoken.Claims;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private final JwtProperties props = new JwtProperties(
            "test-secret-that-is-definitely-long-enough-32b!!", 900, 1209600, "paysphere");
    private final JwtService jwtService = new JwtService(props);

    @Test
    void generatesAndParsesTokenWithClaims() {
        UUID userId = UUID.randomUUID();
        UUID orgId = UUID.randomUUID();
        String token = jwtService.generateAccessToken(userId, "a@b.com", orgId, List.of("PO_APPROVE"));

        Claims claims = jwtService.parse(token);

        assertThat(claims.getSubject()).isEqualTo(userId.toString());
        assertThat(claims.get("email", String.class)).isEqualTo("a@b.com");
        assertThat(claims.get("org", String.class)).isEqualTo(orgId.toString());
        assertThat(claims.get("perms", List.class)).containsExactly("PO_APPROVE");
    }

    @Test
    void rejectsTamperedToken() {
        String token = jwtService.generateAccessToken(UUID.randomUUID(), "a@b.com", null, List.of());
        String tampered = token.substring(0, token.length() - 2) + "xx";
        assertThatThrownBy(() -> jwtService.parse(tampered)).isInstanceOf(RuntimeException.class);
    }
}
