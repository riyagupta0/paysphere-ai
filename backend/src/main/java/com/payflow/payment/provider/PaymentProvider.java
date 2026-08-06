package com.payflow.payment.provider;

import java.math.BigDecimal;

/**
 * Abstraction over a payment gateway. Implementations: {@code MockPaymentProvider}
 * (local, offline) and {@code RazorpayPaymentProvider} (test mode, Phase 9). Selected
 * via {@code PAYMENT_PROVIDER}. The provider never sees or stores card credentials.
 */
public interface PaymentProvider {

    /** Provider code stored on payments (e.g. MOCK, RAZORPAY). */
    String code();

    /** Public checkout key safe to expose to the browser (e.g. Razorpay key_id). */
    String publicKey();

    /** Create a gateway order for the authoritative, server-computed amount. */
    ProviderOrder createOrder(BigDecimal amount, String currency, String receipt);

    /** Verify a webhook signature. Returns true if the payload is authentic. */
    boolean verifyWebhookSignature(String payload, String signature);

    /** Issue a refund; returns the provider refund reference. */
    ProviderRefund refund(String providerPaymentId, BigDecimal amount);

    record ProviderOrder(String orderId) {}

    record ProviderRefund(String refundId) {}
}
