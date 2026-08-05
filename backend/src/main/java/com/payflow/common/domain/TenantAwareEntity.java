package com.payflow.common.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Base for all tenant-owned entities. Carries {@code organization_id} so every
 * business row is scoped to a tenant.
 *
 * <p>In Phase 3 this column is populated from the authenticated tenant context and
 * enforced by tenant-scoped repositories + a Hibernate filter — never trusted from
 * client input. Concrete entities begin extending this from Phase 3 onward.
 */
@Getter
@Setter
@MappedSuperclass
public abstract class TenantAwareEntity extends BaseEntity {

    @Column(name = "organization_id", nullable = false, updatable = false)
    private UUID organizationId;
}
