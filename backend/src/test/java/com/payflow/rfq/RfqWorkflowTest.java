package com.payflow.rfq;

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

/** RFQ lifecycle: create -> invite -> publish -> quote -> compare -> award, plus RBAC. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class RfqWorkflowTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;

    private String token(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"Password123!\"}";
        String json = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(json).get("accessToken").asText();
    }

    private ResultActions send(String url, String token, String body) throws Exception {
        var req = post(url).header("Authorization", "Bearer " + token);
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(req);
    }

    private JsonNode json(ResultActions actions) throws Exception {
        return mapper.readTree(actions.andReturn().getResponse().getContentAsString());
    }

    @Test
    void endToEndRfqToAward() throws Exception {
        String procurement = token("procurement@demo.com");
        String vendorToken = token("vendor@demo.com"); // RFQ_RESPOND

        // Two vendor ids from the seeded catalog.
        JsonNode vendors = mapper.readTree(mockMvc.perform(get("/api/v1/vendors?size=2")
                        .header("Authorization", "Bearer " + procurement))
                .andReturn().getResponse().getContentAsString());
        String v1 = vendors.get("content").get(0).get("id").asText();
        String v2 = vendors.get("content").get(1).get("id").asText();

        // Create RFQ with one item.
        JsonNode rfq = json(send("/api/v1/rfqs", procurement,
                "{\"title\":\"Test RFQ\",\"items\":[{\"description\":\"Widgets\",\"quantity\":10}]}")
                .andExpect(status().isOk()));
        String rfqId = rfq.get("id").asText();
        String itemId = rfq.get("items").get(0).get("id").asText();

        send("/api/v1/rfqs/" + rfqId + "/vendors", procurement,
                "{\"vendorIds\":[\"" + v1 + "\",\"" + v2 + "\"]}").andExpect(status().isOk());
        send("/api/v1/rfqs/" + rfqId + "/publish", procurement, null).andExpect(status().isOk());

        // Two quotations at different prices.
        quote(rfqId, vendorToken, v1, itemId, 100);
        quote(rfqId, vendorToken, v2, itemId, 90);

        JsonNode compare = json(mockMvc.perform(get("/api/v1/rfqs/" + rfqId + "/compare")
                .header("Authorization", "Bearer " + procurement)).andExpect(status().isOk()));
        assertThat(compare.size()).isEqualTo(2);
        assertThat(compare.get(0).get("lowestTotal").asBoolean()).isTrue(); // sorted lowest first

        String winningQuotation = compare.get(0).get("quotationId").asText();
        JsonNode awarded = json(send("/api/v1/rfqs/" + rfqId + "/award", procurement,
                "{\"quotationId\":\"" + winningQuotation + "\"}").andExpect(status().isOk()));
        assertThat(awarded.get("status").asText()).isEqualTo("AWARDED");
    }

    private void quote(String rfqId, String vendorToken, String vendorId, String itemId, int unit) throws Exception {
        send("/api/v1/rfqs/" + rfqId + "/quotations", vendorToken,
                "{\"vendorId\":\"" + vendorId + "\",\"shipping\":50,\"lines\":[{\"rfqItemId\":\""
                        + itemId + "\",\"unitPrice\":" + unit + ",\"taxRate\":18,\"leadDays\":7}]}")
                .andExpect(status().isOk());
    }

    @Test
    void publishRequiresItemsAndVendors_andBuyerCannotCreate() throws Exception {
        String procurement = token("procurement@demo.com");
        JsonNode rfq = json(send("/api/v1/rfqs", procurement,
                "{\"title\":\"Incomplete\",\"items\":[{\"description\":\"X\",\"quantity\":1}]}")
                .andExpect(status().isOk()));
        // No vendors invited yet → publish is a business-rule error.
        send("/api/v1/rfqs/" + rfq.get("id").asText() + "/publish", procurement, null)
                .andExpect(status().isUnprocessableEntity());

        // Buyer lacks RFQ_CREATE.
        send("/api/v1/rfqs", token("employee@demo.com"),
                "{\"title\":\"Nope\",\"items\":[{\"description\":\"X\",\"quantity\":1}]}")
                .andExpect(status().isForbidden());
    }
}
