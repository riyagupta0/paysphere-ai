package com.payflow.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.common.util.HashUtil;
import com.payflow.payment.domain.Payment;
import com.payflow.payment.domain.PaymentWebhookEvent;
import com.payflow.payment.provider.PaymentProviderResolver;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Processes payment webhooks safely: verifies the signature, deduplicates by provider
 * event id (so a redelivered event is a no-op) and applies the outcome transactionally.
 */
@Service
public class PaymentWebhookService {

    private static final Logger log = LoggerFactory.getLogger(PaymentWebhookService.class);

    public enum Result { PROCESSED, DUPLICATE, INVALID_SIGNATURE, UNKNOWN_PAYMENT }

    public record IncomingEvent(String provider, String providerEventId, String providerOrderId,
                                String providerPaymentId, String eventType) {}

    private final PaymentRepository paymentRepository;
    private final PaymentWebhookEventRepository eventRepository;
    private final PaymentService paymentService;
    private final PaymentProviderResolver providerResolver;
    private final ObjectMapper objectMapper;

    public PaymentWebhookService(PaymentRepository paymentRepository,
                                 PaymentWebhookEventRepository eventRepository,
                                 PaymentService paymentService, PaymentProviderResolver providerResolver,
                                 ObjectMapper objectMapper) {
        this.paymentRepository = paymentRepository;
        this.eventRepository = eventRepository;
        this.paymentService = paymentService;
        this.providerResolver = providerResolver;
        this.objectMapper = objectMapper;
    }

    /** Public webhook entrypoint: verify signature over the raw payload, then process. */
    @Transactional
    public Result handleRaw(String payload, String signature) {
        boolean signatureValid = providerResolver.active().verifyWebhookSignature(payload, signature);
        IncomingEvent event;
        try {
            JsonNode node = objectMapper.readTree(payload);
            event = new IncomingEvent(
                    providerResolver.active().code(),
                    node.path("eventId").asText(null),
                    node.path("orderId").asText(null),
                    node.path("paymentId").asText(null),
                    node.path("event").asText("captured"));
        } catch (Exception e) {
            return Result.INVALID_SIGNATURE;
        }
        return process(event, signatureValid, payload);
    }

    /** Dev/UI helper: simulate a gateway callback for the Mock provider (tenant-scoped). */
    @Transactional
    public Result simulate(UUID paymentId, boolean success) {
        UUID orgId = TenantContext.require();
        Payment payment = paymentRepository.findByIdAndOrganizationId(paymentId, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Payment", paymentId));
        IncomingEvent event = new IncomingEvent(payment.getProvider(),
                "sim_" + UUID.randomUUID().toString().replace("-", ""),
                payment.getProviderOrderId(),
                "mock_pay_" + UUID.randomUUID().toString().replace("-", ""),
                success ? "captured" : "failed");
        return process(event, true, "simulated");
    }

    @Transactional
    public Result process(IncomingEvent event, boolean signatureValid, String rawPayload) {
        // Deduplicate: a repeated delivery of the same event id is a no-op.
        var existing = eventRepository.findByProviderAndProviderEventId(event.provider(), event.providerEventId());
        if (existing.isPresent() && existing.get().isProcessed()) {
            return Result.DUPLICATE;
        }
        PaymentWebhookEvent record = existing.orElseGet(PaymentWebhookEvent::new);
        record.setProvider(event.provider());
        record.setProviderEventId(event.providerEventId());
        record.setEventType(event.eventType());
        record.setSignatureValid(signatureValid);
        record.setPayloadHash(HashUtil.sha256Hex(rawPayload == null ? "" : rawPayload));

        if (!signatureValid) {
            record.setProcessed(false);
            eventRepository.save(record);
            log.warn("Rejected webhook with invalid signature (event {})", event.providerEventId());
            return Result.INVALID_SIGNATURE;
        }

        Payment payment = paymentRepository.findByProviderOrderId(event.providerOrderId()).orElse(null);
        if (payment == null) {
            record.setProcessed(true);
            eventRepository.save(record);
            return Result.UNKNOWN_PAYMENT;
        }

        boolean captured = "captured".equalsIgnoreCase(event.eventType())
                || "payment.captured".equalsIgnoreCase(event.eventType());
        paymentService.applyGatewayOutcome(payment, captured, event.providerPaymentId(),
                captured ? null : "GATEWAY_DECLINED");

        record.setProcessed(true);
        eventRepository.save(record);
        return Result.PROCESSED;
    }
}
