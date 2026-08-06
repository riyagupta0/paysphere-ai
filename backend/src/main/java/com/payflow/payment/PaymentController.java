package com.payflow.payment;

import com.payflow.auth.AuthPrincipal;
import com.payflow.common.dto.PageResponse;
import com.payflow.payment.dto.PaymentDtos.CheckoutData;
import com.payflow.payment.dto.PaymentDtos.CreatePaymentRequest;
import com.payflow.payment.dto.PaymentDtos.PaymentDetail;
import com.payflow.payment.dto.PaymentDtos.PaymentSummary;
import com.payflow.payment.dto.PaymentDtos.RefundDto;
import com.payflow.payment.dto.PaymentDtos.RefundRequest;
import com.payflow.payment.dto.PaymentDtos.SimulateRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/payments")
@Tag(name = "Payments")
@SecurityRequirement(name = "bearer-jwt")
public class PaymentController {

    private static final String VIEW = "hasAnyAuthority('PAYMENT_CREATE','PAYMENT_VERIFY','REFUND_CREATE','REFUND_APPROVE')";

    private final PaymentService paymentService;
    private final PaymentWebhookService webhookService;

    public PaymentController(PaymentService paymentService, PaymentWebhookService webhookService) {
        this.paymentService = paymentService;
        this.webhookService = webhookService;
    }

    @PostMapping("/create-order")
    @Operation(summary = "Create a gateway order for a PO (server computes the amount)")
    @PreAuthorize("hasAuthority('PAYMENT_CREATE')")
    public CheckoutData createOrder(@AuthenticationPrincipal AuthPrincipal principal,
                                    @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
                                    @Valid @RequestBody CreatePaymentRequest request) {
        return paymentService.createOrder(principal.id(), request.poId(), idempotencyKey);
    }

    @GetMapping
    @Operation(summary = "List payments")
    @PreAuthorize(VIEW)
    public PageResponse<PaymentSummary> list(Pageable pageable) {
        return paymentService.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Payment details (attempts + refunds)")
    @PreAuthorize(VIEW)
    public PaymentDetail get(@PathVariable UUID id) {
        return paymentService.get(id);
    }

    @PostMapping("/{id}/refund")
    @Operation(summary = "Refund a captured payment (full or partial)")
    @PreAuthorize("hasAuthority('REFUND_CREATE')")
    public RefundDto refund(@AuthenticationPrincipal AuthPrincipal principal,
                            @PathVariable UUID id, @Valid @RequestBody RefundRequest request) {
        return paymentService.refund(principal.id(), id, request.amount(), request.reason());
    }

    @PostMapping("/{id}/simulate")
    @Operation(summary = "Simulate the gateway outcome (Mock provider, dev only)")
    @PreAuthorize("hasAuthority('PAYMENT_VERIFY')")
    public PaymentDetail simulate(@PathVariable UUID id, @Valid @RequestBody SimulateRequest request) {
        webhookService.simulate(id, request.success());
        return paymentService.get(id);
    }
}
