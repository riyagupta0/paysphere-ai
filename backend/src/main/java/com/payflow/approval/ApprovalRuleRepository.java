package com.payflow.approval;

import com.payflow.approval.domain.ApprovalRule;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalRuleRepository extends JpaRepository<ApprovalRule, UUID> {

    List<ApprovalRule> findByOrganizationId(UUID organizationId);
}
