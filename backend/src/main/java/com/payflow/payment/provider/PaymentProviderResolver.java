package com.payflow.payment.provider;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Selects the active {@link PaymentProvider} from {@code app.payment.provider}
 * (mock | razorpay), defaulting to Mock so the app runs with no external dependency.
 */
@Component
public class PaymentProviderResolver {

    private final Map<String, PaymentProvider> byCode;
    private final String configured;

    public PaymentProviderResolver(List<PaymentProvider> providers,
                                   @Value("${app.payment.provider:mock}") String configured) {
        this.byCode = providers.stream()
                .collect(Collectors.toMap(p -> p.code().toLowerCase(), Function.identity()));
        this.configured = configured == null ? "mock" : configured.toLowerCase();
    }

    public PaymentProvider active() {
        PaymentProvider provider = byCode.get(configured);
        return provider != null ? provider : byCode.get(MockPaymentProvider.CODE.toLowerCase());
    }
}
