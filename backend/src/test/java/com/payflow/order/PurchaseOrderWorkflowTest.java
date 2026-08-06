package com.payflow.order;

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

/** PO lifecycle state machine, generate-from-quotation and RBAC. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PurchaseOrderWorkflowTest {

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

    private JsonNode body(ResultActions a) throws Exception {
        return mapper.readTree(a.andReturn().getResponse().getContentAsString());
    }

    private String firstVendorId(String token) throws Exception {
        JsonNode j = mapper.readTree(mockMvc.perform(get("/api/v1/vendors?size=1")
                .header("Authorization", "Bearer " + token)).andReturn().getResponse().getContentAsString());
        return j.get("content").get(0).get("id").asText();
    }

    @Test
    void manualPoLifecycle() throws Exception {
        String proc = token("procurement@demo.com");
        String vendorId = firstVendorId(proc);
        String created = mockMvc.perform(post("/api/v1/purchase-orders")
                        .header("Authorization", "Bearer " + proc).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vendorId\":\"" + vendorId + "\",\"shipping\":100,\"items\":[{\"description\":\"Bolts\","
                                + "\"quantity\":100,\"unitPrice\":12.50,\"taxRate\":18}]}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        JsonNode po = mapper.readTree(created);
        String id = po.get("id").asText();
        assertThat(po.get("status").asText()).isEqualTo("DRAFT");
        assertThat(po.get("total").asDouble()).isGreaterThan(0);

        send("/api/v1/purchase-orders/" + id + "/submit", proc, null).andExpect(status().isOk());
        String mgr = token("manager@demo.com");
        send("/api/v1/purchase-orders/" + id + "/approve", mgr, null).andExpect(status().isOk());
        send("/api/v1/purchase-orders/" + id + "/send", mgr, null).andExpect(status().isOk());
        assertThat(body(send("/api/v1/purchase-orders/" + id + "/acknowledge", mgr, null)
                .andExpect(status().isOk())).get("status").asText()).isEqualTo("ACKNOWLEDGED");
    }

    @Test
    void invalidTransitionIsRejected() throws Exception {
        String proc = token("procurement@demo.com");
        String vendorId = firstVendorId(proc);
        String id = body(mockMvc.perform(post("/api/v1/purchase-orders")
                        .header("Authorization", "Bearer " + proc).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"vendorId\":\"" + vendorId + "\",\"items\":[{\"description\":\"X\",\"quantity\":1,\"unitPrice\":5}]}"))
                .andExpect(status().isOk())).get("id").asText();
        // Approve while still DRAFT (must submit first) -> 422.
        send("/api/v1/purchase-orders/" + id + "/approve", token("manager@demo.com"), null)
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void buyerCannotCreatePo() throws Exception {
        String proc = token("procurement@demo.com");
        String vendorId = firstVendorId(proc);
        send("/api/v1/purchase-orders", token("employee@demo.com"),
                "{\"vendorId\":\"" + vendorId + "\",\"items\":[{\"description\":\"X\",\"quantity\":1,\"unitPrice\":5}]}")
                .andExpect(status().isForbidden());
    }

    @Test
    void generatePoFromAwardedQuotation() throws Exception {
        String proc = token("procurement@demo.com");
        String vendorToken = token("vendor@demo.com");
        String vendorId = firstVendorId(proc);

        JsonNode rfq = body(send("/api/v1/rfqs", proc,
                "{\"title\":\"PO gen RFQ\",\"items\":[{\"description\":\"Cable\",\"quantity\":5}]}")
                .andExpect(status().isOk()));
        String rfqId = rfq.get("id").asText();
        String itemId = rfq.get("items").get(0).get("id").asText();
        send("/api/v1/rfqs/" + rfqId + "/vendors", proc, "{\"vendorIds\":[\"" + vendorId + "\"]}").andExpect(status().isOk());
        send("/api/v1/rfqs/" + rfqId + "/publish", proc, null).andExpect(status().isOk());
        send("/api/v1/rfqs/" + rfqId + "/quotations", vendorToken,
                "{\"vendorId\":\"" + vendorId + "\",\"shipping\":0,\"lines\":[{\"rfqItemId\":\"" + itemId
                        + "\",\"unitPrice\":200,\"taxRate\":18,\"leadDays\":5}]}").andExpect(status().isOk());
        JsonNode compare = body(mockMvc.perform(get("/api/v1/rfqs/" + rfqId + "/compare")
                .header("Authorization", "Bearer " + proc)).andExpect(status().isOk()));
        String quotationId = compare.get(0).get("quotationId").asText();
        send("/api/v1/rfqs/" + rfqId + "/award", proc, "{\"quotationId\":\"" + quotationId + "\"}").andExpect(status().isOk());

        JsonNode poDetail = body(send("/api/v1/purchase-orders/from-quotation", proc,
                "{\"rfqId\":\"" + rfqId + "\",\"quotationId\":\"" + quotationId + "\"}").andExpect(status().isOk()));
        assertThat(poDetail.get("items").size()).isEqualTo(1);
        assertThat(poDetail.get("total").asDouble()).isGreaterThan(0);
    }
}
