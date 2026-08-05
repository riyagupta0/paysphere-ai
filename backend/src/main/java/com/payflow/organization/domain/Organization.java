package com.payflow.organization.domain;

import com.payflow.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** A tenant. Every business record is ultimately owned by an organization. */
@Getter
@Setter
@Entity
@Table(name = "organizations")
public class Organization extends BaseEntity {

    @Column(nullable = false, length = 150)
    private String name;

    @Column(name = "legal_name", length = 200)
    private String legalName;

    @Column(name = "tax_id", length = 30)
    private String taxId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrganizationStatus status = OrganizationStatus.ACTIVE;

    @Column(name = "default_currency", nullable = false, length = 3)
    private String defaultCurrency = "INR";

    @Column(nullable = false, length = 10)
    private String locale = "en";

    @Column(nullable = false, length = 50)
    private String timezone = "Asia/Kolkata";
}
