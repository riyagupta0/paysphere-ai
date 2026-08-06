package com.payflow.approval;

import com.payflow.approval.domain.ApprovalRule;
import com.payflow.approval.domain.ApprovalStep;
import com.payflow.approval.domain.ApprovalStepStatus;
import com.payflow.common.error.BusinessRuleException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Generic approval engine driven by per-org {@link ApprovalRule}s. Builds an ordered
 * chain of steps for an entity+amount and processes sequential approve/reject actions.
 */
@Service
public class ApprovalService {

    public enum Outcome { AUTO_APPROVED, PENDING, APPROVED, REJECTED }

    private final ApprovalRuleRepository ruleRepository;
    private final ApprovalStepRepository stepRepository;

    public ApprovalService(ApprovalRuleRepository ruleRepository, ApprovalStepRepository stepRepository) {
        this.ruleRepository = ruleRepository;
        this.stepRepository = stepRepository;
    }

    /** Create the approval chain for an entity. Returns AUTO_APPROVED when no rule applies. */
    @Transactional
    public Outcome buildSteps(String entityType, UUID entityId, UUID orgId, BigDecimal amount) {
        ApprovalRule rule = ruleRepository.findByOrganizationId(orgId).stream()
                .filter(r -> r.matches(amount))
                .min(Comparator.comparing(ApprovalRule::getMinAmount))
                .orElse(null);
        List<String> roles = rule == null ? List.of() : rule.approverRoleList();
        if (roles.isEmpty()) {
            return Outcome.AUTO_APPROVED;
        }
        int order = 1;
        for (String role : roles) {
            ApprovalStep step = new ApprovalStep();
            step.setOrganizationId(orgId);
            step.setEntityType(entityType);
            step.setEntityId(entityId);
            step.setStepOrder(order++);
            step.setRequiredRole(role);
            step.setStatus(ApprovalStepStatus.PENDING);
            stepRepository.save(step);
        }
        return Outcome.PENDING;
    }

    @Transactional(readOnly = true)
    public List<ApprovalStep> steps(String entityType, UUID entityId) {
        return stepRepository.findByEntityTypeAndEntityIdOrderByStepOrder(entityType, entityId);
    }

    @Transactional
    public Outcome approve(String entityType, UUID entityId, UUID approverId, Set<String> approverRoles) {
        List<ApprovalStep> steps = stepRepository
                .findByEntityTypeAndEntityIdOrderByStepOrder(entityType, entityId);
        ApprovalStep current = currentPending(steps);
        requireRole(current, approverRoles);
        current.setStatus(ApprovalStepStatus.APPROVED);
        current.setApproverId(approverId);
        current.setActedAt(Instant.now());
        boolean moreRemain = steps.stream()
                .anyMatch(s -> !s.getId().equals(current.getId()) && s.getStatus() == ApprovalStepStatus.PENDING);
        return moreRemain ? Outcome.PENDING : Outcome.APPROVED;
    }

    @Transactional
    public Outcome reject(String entityType, UUID entityId, UUID approverId,
                          Set<String> approverRoles, String reason) {
        List<ApprovalStep> steps = stepRepository
                .findByEntityTypeAndEntityIdOrderByStepOrder(entityType, entityId);
        ApprovalStep current = currentPending(steps);
        requireRole(current, approverRoles);
        current.setStatus(ApprovalStepStatus.REJECTED);
        current.setApproverId(approverId);
        current.setReason(reason);
        current.setActedAt(Instant.now());
        return Outcome.REJECTED;
    }

    private ApprovalStep currentPending(List<ApprovalStep> steps) {
        return steps.stream()
                .filter(s -> s.getStatus() == ApprovalStepStatus.PENDING)
                .findFirst()
                .orElseThrow(() -> new BusinessRuleException("NO_PENDING_STEP",
                        "There is no pending approval step to act on"));
    }

    private void requireRole(ApprovalStep step, Set<String> approverRoles) {
        if (!approverRoles.contains(step.getRequiredRole())) {
            throw new AccessDeniedException("Your role cannot act on this approval step");
        }
    }
}
