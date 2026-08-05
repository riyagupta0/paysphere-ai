package com.payflow.catalog;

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
import org.springframework.test.web.servlet.ResultActions;

/** Vendor onboarding/approval, product approval state machine, FTS search, tenant isolation and RBAC. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String token(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"Password123!\"}";
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json).get("accessToken").asText();
    }

    private JsonNode getJson(String url, String token) throws Exception {
        String json = mockMvc.perform(get(url).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    private ResultActions postJson(String url, String token, String body) throws Exception {
        return mockMvc.perform(post(url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private String firstVendorId(String token) throws Exception {
        return getJson("/api/v1/vendors?size=1", token).get("content").get(0).get("id").asText();
    }

    @Test
    void fullTextSearchFindsSeededProducts() throws Exception {
        String t = token("procurement@demo.com");
        JsonNode res = getJson("/api/v1/products?q=laptop", t);
        assertThat(res.get("totalElements").asInt()).isGreaterThanOrEqualTo(1);
        assertThat(res.get("content").get(0).get("name").asText().toLowerCase()).contains("laptop");
    }

    @Test
    void productsAreIsolatedByTenant() throws Exception {
        String acme = token("procurement@demo.com");
        String vendorId = firstVendorId(acme);
        String unique = "ZzUniqueAcmeWidget";
        postJson("/api/v1/products", acme,
                "{\"vendorId\":\"" + vendorId + "\",\"sku\":\"ISO-UNIQ-1\",\"name\":\"" + unique
                        + "\",\"price\":100.00}")
                .andExpect(status().isOk());

        assertThat(getJson("/api/v1/products?q=" + unique, acme).get("totalElements").asInt())
                .isEqualTo(1);
        // A user in another tenant must not see it.
        assertThat(getJson("/api/v1/products?q=" + unique, token("globex.admin@demo.com"))
                .get("totalElements").asInt()).isZero();
    }

    @Test
    void vendorOnboardingAndApprovalStateMachine() throws Exception {
        String procurement = token("procurement@demo.com");
        String created = postJson("/api/v1/vendors", procurement,
                "{\"legalName\":\"Test Vendor One Pvt Ltd\",\"displayName\":\"Test Vendor One\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode vendor = objectMapper.readTree(created);
        assertThat(vendor.get("status").asText()).isEqualTo("PENDING");
        String vendorId = vendor.get("id").asText();

        String admin = token("orgadmin@demo.com");
        postJson("/api/v1/vendors/" + vendorId + "/approve", admin, "")
                .andExpect(status().isOk());
        // Re-approving an already-approved vendor is an invalid transition.
        postJson("/api/v1/vendors/" + vendorId + "/approve", admin, "")
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void productApprovalStateMachine() throws Exception {
        String t = token("procurement@demo.com");
        String vendorId = firstVendorId(t);
        String created = postJson("/api/v1/products", t,
                "{\"vendorId\":\"" + vendorId + "\",\"sku\":\"SM-1\",\"name\":\"State Machine Item\",\"price\":10.00}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).get("id").asText();

        postJson("/api/v1/products/" + id + "/submit", t, "").andExpect(status().isOk());
        postJson("/api/v1/products/" + id + "/approve", t, "").andExpect(status().isOk());
        // Approving again is invalid (already APPROVED).
        postJson("/api/v1/products/" + id + "/approve", t, "").andExpect(status().isUnprocessableEntity());
    }

    @Test
    void buyerCannotCreateVendorsOrProducts() throws Exception {
        String buyer = token("employee@demo.com"); // BUYER: no VENDOR_CREATE / PRODUCT_CREATE
        postJson("/api/v1/vendors", buyer,
                "{\"legalName\":\"X Pvt Ltd\",\"displayName\":\"X\"}")
                .andExpect(status().isForbidden());
        postJson("/api/v1/products", buyer,
                "{\"vendorId\":\"" + firstVendorId(token("procurement@demo.com"))
                        + "\",\"sku\":\"NOPE-1\",\"name\":\"Nope\",\"price\":1.00}")
                .andExpect(status().isForbidden());
    }
}
