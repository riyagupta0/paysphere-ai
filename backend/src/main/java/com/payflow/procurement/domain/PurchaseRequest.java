package com.payflow.procurement.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** An internal purchase request raised by an employee (tenant-owned). */
@Getter
@Setter
@Entity
@Table(name = "purchase_requests")
public class PurchaseRequest extends TenantAwareEntity {

    @Column(name = "requester_id", nullable = false)
    private UUID requesterId;

    @Column(name = "department_id")
    private UUID departmentId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PurchaseRequestStatus status = PurchaseRequestStatus.DRAFT;

    @Column(name = "total_estimate", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalEstimate = BigDecimal.ZERO;

    @Column(nullable = false, length = 3)
    private String currency = "INR";

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @OneToMany(mappedBy = "purchaseRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PurchaseRequestItem> items = new ArrayList<>();

    public void addItem(PurchaseRequestItem item) {
        item.setPurchaseRequest(this);
        items.add(item);
    }

    public void recomputeTotal() {
        this.totalEstimate = items.stream()
                .map(PurchaseRequestItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
