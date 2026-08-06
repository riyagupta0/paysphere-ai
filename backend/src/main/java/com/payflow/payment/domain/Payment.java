package com.payflow.payment.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A payment against a purchase order, processed via an abstracted provider. */
@Getter
@Setter
@Entity
@Table(name = "payments")
public class Payment extends TenantAwareEntity {

    @Column(name = "po_id")
    private UUID poId;

    @Column(nullable = false, length = 30)
    private String provider;

    @Column(name = "provider_order_id", length = 120)
    private String providerOrderId;

    @Column(name = "provider_payment_id", length = 120)
    private String providerPaymentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private PaymentStatus status = PaymentStatus.CREATED;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "refunded_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "idempotency_key", nullable = false, length = 80)
    private String idempotencyKey;

    @Column(name = "failure_code", length = 60)
    private String failureCode;

    @Column(name = "created_by")
    private UUID createdBy;

    public BigDecimal capturedRemaining() {
        return amount.subtract(refundedAmount);
    }
}
