package com.payflow.procurement;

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

/** Purchase-request creation, tiered multi-step approval, RBAC and tenant isolation. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PurchaseRequestWorkflowTest {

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

    private ResultActions doPost(String url, String token, String body) throws Exception {
        var req = post(url).header("Authorization", "Bearer " + token);
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(req);
    }

    /** Create + submit a PR with a single line item; returns its id. */
    private String createAndSubmit(String token, String title, int qty, long unit) throws Exception {
        String body = "{\"title\":\"" + title + "\",\"items\":[{\"description\":\"Item\",\"quantity\":"
                + qty + ",\"estimatedUnitPrice\":" + unit + "}]}";
        String created = doPost("/api/v1/purchase-requests", token, body)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String id = objectMapper.readTree(created).get("id").asText();
        doPost("/api/v1/purchase-requests/" + id + "/submit", token, null).andExpect(status().isOk());
        return id;
    }

    private JsonNode approve(String id, String token) throws Exception {
        String json = doPost("/api/v1/purchase-requests/" + id + "/approve", token, null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(json);
    }

    @Test
    void smallRequestIsSingleStepApproval() throws Exception {
        String id = createAndSubmit(token("employee@demo.com"), "Small buy", 2, 1000); // 2,000 -> tier 1
        JsonNode result = approve(id, token("manager@demo.com"));                       // APPROVER
        assertThat(result.get("status").asText()).isEqualTo("APPROVED");
    }

    @Test
    void largeRequestNeedsTwoApprovals() throws Exception {
        String id = createAndSubmit(token("employee@demo.com"), "Large buy", 2, 55000); // 110,000 -> tier 3
        assertThat(approve(id, token("manager@demo.com")).get("status").asText()).isEqualTo("SUBMITTED");
        assertThat(approve(id, token("finance@demo.com")).get("status").asText()).isEqualTo("APPROVED");
    }

    @Test
    void wrongRoleCannotActOnStep() throws Exception {
        String id = createAndSubmit(token("employee@demo.com"), "Mid buy", 1, 50000); // tier 2: APPROVER first
        doPost("/api/v1/purchase-requests/" + id + "/approve", token("finance@demo.com"), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectRequiresReason() throws Exception {
        String id = createAndSubmit(token("employee@demo.com"), "To reject", 2, 1000);
        String manager = token("manager@demo.com");
        doPost("/api/v1/purchase-requests/" + id + "/reject", manager, "{\"reason\":\"\"}")
                .andExpect(status().isBadRequest());
        String json = doPost("/api/v1/purchase-requests/" + id + "/reject", manager,
                "{\"reason\":\"Out of budget this quarter\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(json).get("status").asText()).isEqualTo("REJECTED");
    }

    @Test
    void buyerCannotApprove() throws Exception {
        String employee = token("employee@demo.com");
        String id = createAndSubmit(employee, "Buyer approve attempt", 2, 1000);
        doPost("/api/v1/purchase-requests/" + id + "/approve", employee, null)
                .andExpect(status().isForbidden());
    }

    @Test
    void requestsAreTenantIsolated() throws Exception {
        String id = createAndSubmit(token("employee@demo.com"), "Acme only", 1, 500);
        mockMvc.perform(get("/api/v1/purchase-requests/" + id)
                        .header("Authorization", "Bearer " + token("globex.admin@demo.com")))
                .andExpect(status().isNotFound());
    }
}
