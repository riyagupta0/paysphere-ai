package com.payflow.procurement;

import com.payflow.approval.ApprovalService;
import com.payflow.audit.AuditService;
import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.iam.repository.UserRepository;
import com.payflow.procurement.domain.PurchaseRequest;
import com.payflow.procurement.domain.PurchaseRequestItem;
import com.payflow.procurement.domain.PurchaseRequestStatus;
import com.payflow.procurement.dto.PurchaseRequestDtos.ApprovalStepDto;
import com.payflow.procurement.dto.PurchaseRequestDtos.CreatePurchaseRequestRequest;
import com.payflow.procurement.dto.PurchaseRequestDtos.ItemDto;
import com.payflow.procurement.dto.PurchaseRequestDtos.PurchaseRequestDetail;
import com.payflow.procurement.dto.PurchaseRequestDtos.PurchaseRequestSummary;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Purchase-request lifecycle with configurable multi-step approval and auditing. */
@Service
public class PurchaseRequestService {

    public static final String ENTITY_TYPE = "PURCHASE_REQUEST";

    private final PurchaseRequestRepository repository;
    private final ApprovalService approvalService;
    private final AuditService auditService;
    private final UserRepository userRepository;

    public PurchaseRequestService(PurchaseRequestRepository repository, ApprovalService approvalService,
                                  AuditService auditService, UserRepository userRepository) {
        this.repository = repository;
        this.approvalService = approvalService;
        this.auditService = auditService;
        this.userRepository = userRepository;
    }

    @Transactional
    public PurchaseRequestDetail create(UUID requesterId, CreatePurchaseRequestRequest request) {
        UUID orgId = TenantContext.require();
        PurchaseRequest pr = new PurchaseRequest();
        pr.setOrganizationId(orgId);
        pr.setRequesterId(requesterId);
        pr.setDepartmentId(request.departmentId());
        pr.setTitle(request.title());
        pr.setJustification(request.justification());
        pr.setStatus(PurchaseRequestStatus.DRAFT);
        request.items().forEach(in -> {
            PurchaseRequestItem item = new PurchaseRequestItem();
            item.setProductId(in.productId());
            item.setDescription(in.description());
            item.setQuantity(in.quantity());
            BigDecimal unit = in.estimatedUnitPrice() == null ? BigDecimal.ZERO : in.estimatedUnitPrice();
            item.setEstimatedUnitPrice(unit);
            item.setLineTotal(unit.multiply(BigDecimal.valueOf(in.quantity()))); // authoritative
            pr.addItem(item);
        });
        pr.recomputeTotal();
        repository.save(pr);
        auditService.record("PR_CREATED", ENTITY_TYPE, pr.getId(), "Created: " + pr.getTitle());
        return detail(pr);
    }

    @Transactional(readOnly = true)
    public PageResponse<PurchaseRequestSummary> list(PurchaseRequestStatus status, Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<PurchaseRequest> page = (status == null)
                ? repository.findByOrganizationIdOrderByCreatedAtDesc(orgId, pageable)
                : repository.findByOrganizationIdAndStatusOrderByCreatedAtDesc(orgId, status, pageable);
        return PageResponse.from(page, page.map(PurchaseRequestSummary::from).getContent());
    }

    @Transactional(readOnly = true)
    public PurchaseRequestDetail get(UUID id) {
        return detail(load(id));
    }

    @Transactional
    public PurchaseRequestDetail submit(UUID id) {
        PurchaseRequest pr = load(id);
        if (pr.getStatus() != PurchaseRequestStatus.DRAFT) {
            throw new BusinessRuleException("PR_INVALID_TRANSITION", "Only a DRAFT request can be submitted");
        }
        pr.setStatus(PurchaseRequestStatus.SUBMITTED);
        pr.setSubmittedAt(Instant.now());
        ApprovalService.Outcome outcome = approvalService.buildSteps(
                ENTITY_TYPE, pr.getId(), pr.getOrganizationId(), pr.getTotalEstimate());
        if (outcome == ApprovalService.Outcome.AUTO_APPROVED) {
            pr.setStatus(PurchaseRequestStatus.APPROVED);
        }
        auditService.record("PR_SUBMITTED", ENTITY_TYPE, pr.getId(),
                "Submitted for approval (total " + pr.getTotalEstimate() + ")");
        return detail(pr);
    }

    @Transactional
    public PurchaseRequestDetail approve(UUID id, UUID approverId) {
        PurchaseRequest pr = requireSubmitted(id);
        ApprovalService.Outcome outcome = approvalService.approve(
                ENTITY_TYPE, pr.getId(), approverId, approverRoles(approverId));
        if (outcome == ApprovalService.Outcome.APPROVED) {
            pr.setStatus(PurchaseRequestStatus.APPROVED);
        }
        auditService.record("PR_APPROVED_STEP", ENTITY_TYPE, pr.getId(), "Approval step actioned");
        return detail(pr);
    }

    @Transactional
    public PurchaseRequestDetail reject(UUID id, UUID approverId, String reason) {
        PurchaseRequest pr = requireSubmitted(id);
        approvalService.reject(ENTITY_TYPE, pr.getId(), approverId, approverRoles(approverId), reason);
        pr.setStatus(PurchaseRequestStatus.REJECTED);
        auditService.record("PR_REJECTED", ENTITY_TYPE, pr.getId(), "Rejected: " + reason);
        return detail(pr);
    }

    @Transactional
    public PurchaseRequestDetail cancel(UUID id) {
        PurchaseRequest pr = load(id);
        if (pr.getStatus() != PurchaseRequestStatus.DRAFT && pr.getStatus() != PurchaseRequestStatus.SUBMITTED) {
            throw new BusinessRuleException("PR_INVALID_TRANSITION", "Only DRAFT or SUBMITTED requests can be cancelled");
        }
        pr.setStatus(PurchaseRequestStatus.CANCELLED);
        auditService.record("PR_CANCELLED", ENTITY_TYPE, pr.getId(), "Cancelled");
        return detail(pr);
    }

    // ---- helpers ----

    private PurchaseRequest requireSubmitted(UUID id) {
        PurchaseRequest pr = load(id);
        if (pr.getStatus() != PurchaseRequestStatus.SUBMITTED) {
            throw new BusinessRuleException("PR_INVALID_TRANSITION", "Request is not awaiting approval");
        }
        return pr;
    }

    private PurchaseRequest load(UUID id) {
        UUID orgId = TenantContext.require();
        return repository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("PurchaseRequest", id));
    }

    private Set<String> approverRoles(UUID userId) {
        return userRepository.findById(userId)
                .map(u -> u.roleCodes())
                .orElse(Set.of());
    }

    private PurchaseRequestDetail detail(PurchaseRequest pr) {
        List<ItemDto> items = pr.getItems().stream().map(ItemDto::from).toList();
        List<ApprovalStepDto> steps = approvalService.steps(ENTITY_TYPE, pr.getId()).stream()
                .map(ApprovalStepDto::from).toList();
        return new PurchaseRequestDetail(pr.getId(), pr.getTitle(), pr.getJustification(),
                pr.getStatus().name(), pr.getTotalEstimate(), pr.getCurrency(), pr.getRequesterId(),
                pr.getDepartmentId(), pr.getSubmittedAt(), pr.getCreatedAt(), items, steps);
    }
}
