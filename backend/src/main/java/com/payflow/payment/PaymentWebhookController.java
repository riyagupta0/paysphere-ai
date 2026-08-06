package com.payflow.payment;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public payment webhook endpoint (no auth). The signature header is verified by the
 * active provider; duplicate deliveries are ignored. Always returns 200 so the gateway
 * does not retry indefinitely for business-level outcomes.
 */
@RestController
@RequestMapping("${app.api.base-path}/webhooks")
@Tag(name = "Webhooks")
public class PaymentWebhookController {

    private final PaymentWebhookService webhookService;

    public PaymentWebhookController(PaymentWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/payments")
    @Operation(summary = "Payment gateway webhook (signature-verified, idempotent)")
    public ResponseEntity<Map<String, String>> payments(
            @RequestBody String payload,
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature) {
        PaymentWebhookService.Result result = webhookService.handleRaw(payload, signature);
        return ResponseEntity.ok(Map.of("result", result.name()));
    }
}
