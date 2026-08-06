package com.payflow.payment.provider;

import java.math.BigDecimal;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Offline payment provider for local development and tests. Simulates the gateway
 * lifecycle without any external dependency; webhook signatures are always accepted.
 */
@Component
public class MockPaymentProvider implements PaymentProvider {

    public static final String CODE = "MOCK";

    @Override
    public String code() {
        return CODE;
    }

    @Override
    public String publicKey() {
        return "mock_key";
    }

    @Override
    public ProviderOrder createOrder(BigDecimal amount, String currency, String receipt) {
        return new ProviderOrder("mock_order_" + UUID.randomUUID().toString().replace("-", ""));
    }

    @Override
    public boolean verifyWebhookSignature(String payload, String signature) {
        return true; // trusted locally
    }

    @Override
    public ProviderRefund refund(String providerPaymentId, BigDecimal amount) {
        return new ProviderRefund("mock_rfnd_" + UUID.randomUUID().toString().replace("-", ""));
    }
}
