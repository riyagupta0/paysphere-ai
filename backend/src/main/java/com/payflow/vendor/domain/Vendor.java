package com.payflow.vendor.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

/** A supplier onboarded under a buyer organization (tenant-owned). */
@Getter
@Setter
@Entity
@Table(name = "vendors")
public class Vendor extends TenantAwareEntity {

    @Column(name = "legal_name", nullable = false, length = 200)
    private String legalName;

    @Column(name = "display_name", nullable = false, length = 150)
    private String displayName;

    @Column(name = "tax_id", length = 30)
    private String taxId;

    @Column(length = 255)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(length = 100)
    private String city;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VendorStatus status = VendorStatus.PENDING;

    // Performance metrics — seeded now; recomputed from order/delivery history later.
    @Column(nullable = false, precision = 2, scale = 1)
    private BigDecimal rating = BigDecimal.ZERO;

    @Column(name = "on_time_delivery_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal onTimeDeliveryRate = BigDecimal.ZERO;

    @Column(name = "quality_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal qualityScore = BigDecimal.ZERO;

    @Column(name = "response_time_hours", nullable = false)
    private int responseTimeHours = 0;
}
