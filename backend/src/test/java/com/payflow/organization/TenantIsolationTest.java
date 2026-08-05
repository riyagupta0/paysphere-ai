package com.payflow.organization;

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
 * Verifies tenant isolation (PRD TEN-001, master prompt §15): a user in one
 * organization cannot see or affect another organization's data, and cannot switch
 * into an organization they are not a member of.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TenantIsolationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"Password123!\"}";
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("accessToken").asText();
    }

    private JsonNode departments(String token) throws Exception {
        String json = mockMvc.perform(get("/api/v1/organizations/departments")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    private static boolean containsName(JsonNode arr, String name) {
        for (JsonNode n : arr) {
            if (name.equals(n.get("name").asText())) {
                return true;
            }
        }
        return false;
    }

    @Test
    void departmentsAreScopedToTheActiveTenant() throws Exception {
        JsonNode acme = departments(token("procurement@demo.com"));   // Acme member
        JsonNode globex = departments(token("globex.admin@demo.com")); // Globex member

        // "Operations" exists only in Acme; "Sales" only in Globex.
        assertThat(containsName(acme, "Operations")).isTrue();
        assertThat(containsName(acme, "Sales")).isFalse();
        assertThat(containsName(globex, "Sales")).isTrue();
        assertThat(containsName(globex, "Operations")).isFalse();
    }

    @Test
    void createdDepartmentIsVisibleOnlyWithinItsTenant() throws Exception {
        String acmeAdmin = token("orgadmin@demo.com"); // Acme, has ORG_UPDATE
        String name = "QA-Isolation";

        mockMvc.perform(post("/api/v1/organizations/departments")
                        .header("Authorization", "Bearer " + acmeAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isOk());

        assertThat(containsName(departments(acmeAdmin), name)).isTrue();
        assertThat(containsName(departments(token("globex.admin@demo.com")), name)).isFalse();
    }

    @Test
    void creatingDepartmentRequiresOrgUpdatePermission() throws Exception {
        // Procurement Officer has ORG_VIEW but not ORG_UPDATE.
        mockMvc.perform(post("/api/v1/organizations/departments")
                        .header("Authorization", "Bearer " + token("procurement@demo.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"ShouldFail\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cannotSwitchIntoAnOrganizationYouDoNotBelongTo() throws Exception {
        // admin@demo.com belongs to both orgs; read its org list to find the Acme id.
        String adminToken = token("admin@demo.com");
        String meJson = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + adminToken))
                .andReturn().getResponse().getContentAsString();
        JsonNode orgs = objectMapper.readTree(meJson).get("organizations");
        String acmeId = null;
        for (JsonNode o : orgs) {
            if (o.get("name").asText().startsWith("Acme")) {
                acmeId = o.get("id").asText();
            }
        }
        assertThat(acmeId).isNotNull();

        // globex.admin is NOT a member of Acme → switch must be forbidden.
        mockMvc.perform(post("/api/v1/organizations/switch")
                        .header("Authorization", "Bearer " + token("globex.admin@demo.com"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"organizationId\":\"" + acmeId + "\"}"))
                .andExpect(status().isForbidden());
    }
}
