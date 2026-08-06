package com.payflow.payment;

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

/** Mandatory payment scenarios (PRD 45) achievable with the Mock provider. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class PaymentIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper mapper;

    private String token(String email) throws Exception {
        String body = "{\"email\":\"" + email + "\",\"password\":\"Password123!\"}";
        return mapper.readTree(mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private ResultActions send(String url, String token, String body, String... headers) throws Exception {
        var req = post(url).header("Authorization", "Bearer " + token);
        for (int i = 0; i + 1 < headers.length; i += 2) {
            req = req.header(headers[i], headers[i + 1]);
        }
        if (body != null) {
            req = req.contentType(MediaType.APPLICATION_JSON).content(body);
        }
        return mockMvc.perform(req);
    }

    private JsonNode body(ResultActions a) throws Exception {
        return mapper.readTree(a.andReturn().getResponse().getContentAsString());
    }

    /** Create a purchase order (as procurement) and return its id + total. */
    private JsonNode createPo(String procToken) throws Exception {
        JsonNode vendors = body(mockMvc.perform(get("/api/v1/vendors?size=1")
                .header("Authorization", "Bearer " + procToken)));
        String vendorId = vendors.get("content").get(0).get("id").asText();
        return body(send("/api/v1/purchase-orders", procToken,
                "{\"vendorId\":\"" + vendorId + "\",\"items\":[{\"description\":\"Item\",\"quantity\":10,\"unitPrice\":1000,\"taxRate\":18}]}")
                .andExpect(status().isOk()));
    }

    private JsonNode createOrder(String financeToken, String poId, String key) throws Exception {
        return body(send("/api/v1/payments/create-order", financeToken,
                "{\"poId\":\"" + poId + "\"}", "Idempotency-Key", key).andExpect(status().isOk()));
    }

    @Test
    void successfulPaymentAmountFromServerAndCapture() throws Exception {
        String proc = token("procurement@demo.com");
        String finance = token("finance@demo.com");
        JsonNode po = createPo(proc);
        double poTotal = po.get("total").asDouble();

        JsonNode order = createOrder(finance, po.get("id").asText(), "key-success-1");
        assertThat(order.get("amount").asDouble()).isEqualTo(poTotal); // server computed, not client
        String paymentId = order.get("paymentId").asText();

        JsonNode paid = body(send("/api/v1/payments/" + paymentId + "/simulate", finance,
                "{\"success\":true}").andExpect(status().isOk()));
        assertThat(paid.get("status").asText()).isEqualTo("CAPTURED");
    }

    @Test
    void duplicateCreateWithSameKeyReturnsSamePayment() throws Exception {
        String proc = token("procurement@demo.com");
        String finance = token("finance@demo.com");
        String poId = createPo(proc).get("id").asText();
        String id1 = createOrder(finance, poId, "key-idem-1").get("paymentId").asText();
        String id2 = createOrder(finance, poId, "key-idem-1").get("paymentId").asText();
        assertThat(id1).isEqualTo(id2);
    }

    @Test
    void failedPayment() throws Exception {
        String finance = token("finance@demo.com");
        String poId = createPo(token("procurement@demo.com")).get("id").asText();
        String paymentId = createOrder(finance, poId, "key-fail-1").get("paymentId").asText();
        JsonNode failed = body(send("/api/v1/payments/" + paymentId + "/simulate", finance,
                "{\"success\":false}").andExpect(status().isOk()));
        assertThat(failed.get("status").asText()).isEqualTo("FAILED");
    }

    @Test
    void duplicateWebhookIsIgnored() throws Exception {
        String finance = token("finance@demo.com");
        String poId = createPo(token("procurement@demo.com")).get("id").asText();
        JsonNode order = createOrder(finance, poId, "key-wh-1");
        String orderId = order.get("providerOrderId").asText();
        String payload = "{\"eventId\":\"evt-dup-1\",\"orderId\":\"" + orderId
                + "\",\"paymentId\":\"pay_1\",\"event\":\"captured\"}";

        var first = mockMvc.perform(post("/api/v1/webhooks/payments")
                .contentType(MediaType.APPLICATION_JSON).content(payload)
                .header("X-Webhook-Signature", "sig")).andExpect(status().isOk());
        assertThat(body(first).get("result").asText()).isEqualTo("PROCESSED");

        var second = mockMvc.perform(post("/api/v1/webhooks/payments")
                .contentType(MediaType.APPLICATION_JSON).content(payload)
                .header("X-Webhook-Signature", "sig")).andExpect(status().isOk());
        assertThat(body(second).get("result").asText()).isEqualTo("DUPLICATE");

        // Payment captured exactly once.
        assertThat(body(mockMvc.perform(get("/api/v1/payments/" + order.get("paymentId").asText())
                .header("Authorization", "Bearer " + finance))).get("status").asText()).isEqualTo("CAPTURED");
    }

    @Test
    void refundsFullAndPartialAndOverRefundRejected() throws Exception {
        String finance = token("finance@demo.com");
        String poId = createPo(token("procurement@demo.com")).get("id").asText();
        JsonNode order = createOrder(finance, poId, "key-refund-1");
        String paymentId = order.get("paymentId").asText();
        double amount = order.get("amount").asDouble();
        send("/api/v1/payments/" + paymentId + "/simulate", finance, "{\"success\":true}").andExpect(status().isOk());

        // Partial refund.
        send("/api/v1/payments/" + paymentId + "/refund", finance,
                "{\"amount\":100,\"reason\":\"partial\"}").andExpect(status().isOk());
        // Over-refund (more than remaining) rejected.
        send("/api/v1/payments/" + paymentId + "/refund", finance,
                "{\"amount\":" + (amount) + ",\"reason\":\"too much\"}").andExpect(status().isUnprocessableEntity());
        // Refund the remainder -> fully refunded.
        JsonNode full = body(send("/api/v1/payments/" + paymentId + "/refund", finance,
                "{\"amount\":" + (amount - 100) + ",\"reason\":\"rest\"}").andExpect(status().isOk()));
        assertThat(full.get("status").asText()).isEqualTo("PROCESSED");
    }

    @Test
    void unauthorizedRefundIsForbidden() throws Exception {
        String finance = token("finance@demo.com");
        String poId = createPo(token("procurement@demo.com")).get("id").asText();
        JsonNode order = createOrder(finance, poId, "key-authz-1");
        send("/api/v1/payments/" + order.get("paymentId").asText() + "/simulate", finance, "{\"success\":true}");
        // Buyer has no REFUND_CREATE.
        send("/api/v1/payments/" + order.get("paymentId").asText() + "/refund", token("employee@demo.com"),
                "{\"amount\":10,\"reason\":\"x\"}").andExpect(status().isForbidden());
    }

    @Test
    void crossTenantPaymentCreationFails() throws Exception {
        String poId = createPo(token("procurement@demo.com")).get("id").asText(); // Acme PO
        // globex.admin has PAYMENT_CREATE but the PO is in another tenant.
        send("/api/v1/payments/create-order", token("globex.admin@demo.com"),
                "{\"poId\":\"" + poId + "\"}", "Idempotency-Key", "key-xtenant-1")
                .andExpect(status().isNotFound());
    }
}
