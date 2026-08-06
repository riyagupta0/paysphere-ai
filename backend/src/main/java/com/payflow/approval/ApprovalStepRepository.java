package com.payflow.approval;

import com.payflow.approval.domain.ApprovalStep;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApprovalStepRepository extends JpaRepository<ApprovalStep, UUID> {

    List<ApprovalStep> findByEntityTypeAndEntityIdOrderByStepOrder(String entityType, UUID entityId);
}
