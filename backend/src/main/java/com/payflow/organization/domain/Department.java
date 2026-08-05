package com.payflow.organization.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** A department within an organization (tenant-owned). */
@Getter
@Setter
@Entity
@Table(name = "departments")
public class Department extends TenantAwareEntity {

    @Column(nullable = false, length = 120)
    private String name;
}
