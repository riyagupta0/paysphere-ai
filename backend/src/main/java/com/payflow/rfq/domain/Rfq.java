package com.payflow.rfq.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/** A Request for Quotation (tenant-owned). */
@Getter
@Setter
@Entity
@Table(name = "rfqs")
public class Rfq extends TenantAwareEntity {

    @Column(name = "rfq_number", nullable = false, length = 40)
    private String rfqNumber;

    @Column(nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RfqStatus status = RfqStatus.DRAFT;

    @Column(name = "delivery_location", length = 200)
    private String deliveryLocation;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(name = "due_at")
    private Instant dueAt;

    @Column(name = "created_by")
    private UUID createdBy;

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RfqItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "rfq", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<RfqVendor> vendors = new ArrayList<>();

    public void addItem(RfqItem item) {
        item.setRfq(this);
        items.add(item);
    }

    public void addVendor(RfqVendor v) {
        v.setRfq(this);
        vendors.add(v);
    }
}
