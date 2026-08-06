package com.payflow.payment;

import com.payflow.audit.AuditService;
import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.order.PurchaseOrderRepository;
import com.payflow.order.domain.PurchaseOrder;
import com.payflow.payment.domain.Payment;
import com.payflow.payment.domain.PaymentAttempt;
import com.payflow.payment.domain.PaymentStatus;
import com.payflow.payment.domain.Refund;
import com.payflow.payment.dto.PaymentDtos.AttemptDto;
import com.payflow.payment.dto.PaymentDtos.CheckoutData;
import com.payflow.payment.dto.PaymentDtos.PaymentDetail;
import com.payflow.payment.dto.PaymentDtos.PaymentSummary;
import com.payflow.payment.dto.PaymentDtos.RefundDto;
import com.payflow.payment.provider.PaymentProvider;
import com.payflow.payment.provider.PaymentProviderResolver;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Payment orchestration. Amounts are authoritative (from the PO) — the client never
 * supplies them. Create is idempotent by key; gateway outcomes drive an explicit state
 * machine; refunds can never exceed the captured amount.
 */
@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final PaymentAttemptRepository attemptRepository;
    private final RefundRepository refundRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PaymentProviderResolver providerResolver;
    private final AuditService auditService;

    public PaymentService(PaymentRepository paymentRepository, PaymentAttemptRepository attemptRepository,
                          RefundRepository refundRepository, PurchaseOrderRepository purchaseOrderRepository,
                          PaymentProviderResolver providerResolver, AuditService auditService) {
        this.paymentRepository = paymentRepository;
        this.attemptRepository = attemptRepository;
        this.refundRepository = refundRepository;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.providerResolver = providerResolver;
        this.auditService = auditService;
    }

    /** Create (or return existing, for idempotency) a gateway order for a PO's amount. */
    @Transactional
    public CheckoutData createOrder(UUID userId, UUID poId, String idempotencyKey) {
        UUID orgId = TenantContext.require();
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BusinessRuleException("IDEMPOTENCY_KEY_REQUIRED", "Idempotency-Key header is required");
        }
        // Idempotent replay: same key returns the same payment, never a duplicate.
        var existing = paymentRepository.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return checkout(existing.get());
        }
        PurchaseOrder po = purchaseOrderRepository.findByIdAndOrganizationId(poId, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("PurchaseOrder", poId));

        PaymentProvider provider = providerResolver.active();
        BigDecimal amount = po.getTotal(); // authoritative, server-side
        var order = provider.createOrder(amount, po.getCurrency(), po.getPoNumber());

        Payment payment = new Payment();
        payment.setOrganizationId(orgId);
        payment.setPoId(poId);
        payment.setProvider(provider.code());
        payment.setProviderOrderId(order.orderId());
        payment.setStatus(PaymentStatus.PENDING);
        payment.setAmount(amount);
        payment.setCurrency(po.getCurrency());
        payment.setIdempotencyKey(idempotencyKey);
        payment.setCreatedBy(userId);
        paymentRepository.save(payment);
        auditService.record("PAYMENT_CREATED", "PAYMENT", payment.getId(),
                "Order created for " + amount + " " + po.getCurrency());
        return checkout(payment);
    }

    /**
     * Apply a gateway outcome to a payment (used by the webhook handler). Idempotent:
     * re-applying the same terminal outcome is a no-op.
     */
    @Transactional
    public void applyGatewayOutcome(Payment payment, boolean captured, String providerPaymentId, String failureCode) {
        recordAttempt(payment, captured ? "CAPTURED" : "FAILED", providerPaymentId, failureCode);
        if (captured) {
            if (payment.getStatus() == PaymentStatus.CAPTURED || payment.getStatus() == PaymentStatus.SETTLED) {
                return; // already captured — idempotent
            }
            if (payment.getStatus() != PaymentStatus.PENDING && payment.getStatus() != PaymentStatus.AUTHORIZED) {
                throw new BusinessRuleException("PAYMENT_INVALID_TRANSITION",
                        "Cannot capture a payment in status " + payment.getStatus());
            }
            payment.setStatus(PaymentStatus.CAPTURED);
            payment.setProviderPaymentId(providerPaymentId);
            auditService.record("PAYMENT_CAPTURED", "PAYMENT", payment.getId(), "Captured " + payment.getAmount());
        } else {
            if (payment.getStatus() == PaymentStatus.FAILED) {
                return;
            }
            if (payment.getStatus() != PaymentStatus.PENDING && payment.getStatus() != PaymentStatus.AUTHORIZED) {
                throw new BusinessRuleException("PAYMENT_INVALID_TRANSITION",
                        "Cannot fail a payment in status " + payment.getStatus());
            }
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureCode(failureCode);
            auditService.record("PAYMENT_FAILED", "PAYMENT", payment.getId(), "Failed: " + failureCode);
        }
    }

    @Transactional
    public RefundDto refund(UUID userId, UUID paymentId, BigDecimal amount, String reason) {
        Payment payment = load(paymentId);
        if (payment.getStatus() != PaymentStatus.CAPTURED
                && payment.getStatus() != PaymentStatus.SETTLED
                && payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
            throw new BusinessRuleException("REFUND_NOT_ALLOWED", "Only a captured payment can be refunded");
        }
        if (amount.signum() <= 0) {
            throw new BusinessRuleException("REFUND_INVALID_AMOUNT", "Refund amount must be positive");
        }
        if (amount.compareTo(payment.capturedRemaining()) > 0) {
            throw new BusinessRuleException("REFUND_EXCEEDS_CAPTURED",
                    "Refund exceeds the remaining captured amount");
        }
        var providerRefund = providerResolver.active().refund(payment.getProviderPaymentId(), amount);

        Refund refund = new Refund();
        refund.setPaymentId(payment.getId());
        refund.setAmount(amount);
        refund.setStatus("PROCESSED");
        refund.setProviderRefundId(providerRefund.refundId());
        refund.setReason(reason);
        refund.setCreatedBy(userId);
        refundRepository.save(refund);

        payment.setRefundedAmount(payment.getRefundedAmount().add(amount));
        payment.setStatus(payment.getRefundedAmount().compareTo(payment.getAmount()) >= 0
                ? PaymentStatus.REFUNDED : PaymentStatus.PARTIALLY_REFUNDED);
        auditService.record("REFUND_CREATED", "PAYMENT", payment.getId(),
                "Refunded " + amount + " (" + payment.getStatus() + ")");
        return new RefundDto(refund.getId(), refund.getAmount(), refund.getStatus(), refund.getReason(), refund.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public PageResponse<PaymentSummary> list(Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<Payment> page = paymentRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId, pageable);
        return PageResponse.from(page, page.map(p -> new PaymentSummary(p.getId(), p.getPoId(),
                p.getProvider(), p.getStatus().name(), p.getAmount(), p.getRefundedAmount(),
                p.getCurrency(), p.getCreatedAt())).getContent());
    }

    @Transactional(readOnly = true)
    public PaymentDetail get(UUID id) {
        return detail(load(id));
    }

    private void recordAttempt(Payment payment, String status, String providerPaymentId, String failureCode) {
        PaymentAttempt attempt = new PaymentAttempt();
        attempt.setPaymentId(payment.getId());
        attempt.setAttemptNo(attemptRepository.countByPaymentId(payment.getId()) + 1);
        attempt.setStatus(status);
        attempt.setProviderPaymentId(providerPaymentId);
        attempt.setFailureCode(failureCode);
        attemptRepository.save(attempt);
    }

    private Payment load(UUID id) {
        UUID orgId = TenantContext.require();
        return paymentRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Payment", id));
    }

    private CheckoutData checkout(Payment p) {
        // Never return provider secrets — only the public key the checkout widget needs.
        return new CheckoutData(p.getId(), p.getProvider(), p.getProviderOrderId(),
                providerResolver.active().publicKey(), p.getAmount(), p.getCurrency(), p.getStatus().name());
    }

    private PaymentDetail detail(Payment p) {
        List<AttemptDto> attempts = attemptRepository.findByPaymentIdOrderByAttemptNo(p.getId()).stream()
                .map(a -> new AttemptDto(a.getAttemptNo(), a.getStatus(), a.getFailureCode(), a.getCreatedAt()))
                .toList();
        List<RefundDto> refunds = refundRepository.findByPaymentIdOrderByCreatedAt(p.getId()).stream()
                .map(r -> new RefundDto(r.getId(), r.getAmount(), r.getStatus(), r.getReason(), r.getCreatedAt()))
                .toList();
        return new PaymentDetail(p.getId(), p.getPoId(), p.getProvider(), p.getProviderOrderId(),
                p.getProviderPaymentId(), p.getStatus().name(), p.getAmount(), p.getRefundedAmount(),
                p.getCurrency(), p.getFailureCode(), p.getCreatedAt(), attempts, refunds);
    }
}
