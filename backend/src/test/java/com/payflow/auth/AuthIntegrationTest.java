package com.payflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end auth + RBAC security tests against a real Postgres (Testcontainers),
 * using the seeded demo accounts. Covers PRD 46 security cases.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private JsonNode login(String email, String password) throws Exception {
        String body = objectMapper.writeValueAsString(
                new java.util.HashMap<>() {{ put("email", email); put("password", password); }});
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    @Test
    void loginReturnsTokensAndProfile() throws Exception {
        JsonNode res = login("admin@demo.com", "Password123!");
        assertThat(res.get("accessToken").asText()).isNotBlank();
        assertThat(res.get("refreshToken").asText()).isNotBlank();
        assertThat(res.get("user").get("permissions")).isNotEmpty();
    }

    @Test
    void loginWithWrongPasswordIsUnauthorized() throws Exception {
        String body = "{\"email\":\"admin@demo.com\",\"password\":\"wrong-password\"}";
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCanListUsersButBuyerIsForbidden() throws Exception {
        String adminToken = login("admin@demo.com", "Password123!").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        String buyerToken = login("employee@demo.com", "Password123!").get("accessToken").asText();
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void meReturnsCurrentUser() throws Exception {
        String token = login("finance@demo.com", "Password123!").get("accessToken").asText();
        String json = mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(json).get("email").asText()).isEqualTo("finance@demo.com");
    }

    @Test
    void invalidTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/users").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshRotatesAndOldTokenIsRejected() throws Exception {
        String refresh = login("manager@demo.com", "Password123!").get("refreshToken").asText();

        // First rotation succeeds.
        String refreshBody = objectMapper.writeValueAsString(
                new java.util.HashMap<>() {{ put("refreshToken", refresh); }});
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody))
                .andExpect(status().isOk());

        // Reusing the now-rotated token is rejected.
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON).content(refreshBody))
                .andExpect(status().isUnauthorized());
    }
}
