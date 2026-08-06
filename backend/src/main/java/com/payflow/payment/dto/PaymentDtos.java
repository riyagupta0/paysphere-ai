package com.payflow.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class PaymentDtos {

    private PaymentDtos() {}

    /** The client sends only the PO reference; the backend computes the amount. */
    public record CreatePaymentRequest(@NotNull UUID poId) {}

    /** Safe checkout data returned to the client (no secrets). */
    public record CheckoutData(UUID paymentId, String provider, String providerOrderId,
                               String checkoutKey, BigDecimal amount, String currency, String status) {}

    public record RefundRequest(@NotNull @DecimalMin("0.01") BigDecimal amount, String reason) {}

    /** Dev-only endpoint to simulate the gateway outcome for the Mock provider. */
    public record SimulateRequest(boolean success) {}

    public record AttemptDto(int attemptNo, String status, String failureCode, Instant createdAt) {}

    public record RefundDto(UUID id, BigDecimal amount, String status, String reason, Instant createdAt) {}

    public record PaymentSummary(UUID id, UUID poId, String provider, String status,
                                 BigDecimal amount, BigDecimal refundedAmount, String currency, Instant createdAt) {}

    public record PaymentDetail(UUID id, UUID poId, String provider, String providerOrderId,
                                String providerPaymentId, String status, BigDecimal amount,
                                BigDecimal refundedAmount, String currency, String failureCode, Instant createdAt,
                                List<AttemptDto> attempts, List<RefundDto> refunds) {}
}
