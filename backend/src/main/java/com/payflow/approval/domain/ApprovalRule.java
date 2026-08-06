package com.payflow.approval.domain;

import com.payflow.common.domain.TenantAwareEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/**
 * A per-organization approval tier: amounts in [minAmount, maxAmount) require the
 * ordered {@code approverRoles} to approve. Configurable data (rows), not code.
 */
@Getter
@Setter
@Entity
@Table(name = "approval_rules")
public class ApprovalRule extends TenantAwareEntity {

    @Column(name = "min_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal minAmount = BigDecimal.ZERO;

    @Column(name = "max_amount", precision = 19, scale = 4)
    private BigDecimal maxAmount;

    @Column(name = "approver_roles", nullable = false, length = 255)
    private String approverRoles;

    public List<String> approverRoleList() {
        return Arrays.stream(approverRoles.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    public boolean matches(BigDecimal amount) {
        boolean aboveMin = amount.compareTo(minAmount) >= 0;
        boolean belowMax = maxAmount == null || amount.compareTo(maxAmount) < 0;
        return aboveMin && belowMax;
    }
}
