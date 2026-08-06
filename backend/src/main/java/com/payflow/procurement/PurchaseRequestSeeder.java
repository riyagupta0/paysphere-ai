package com.payflow.procurement;

import com.payflow.approval.ApprovalService;
import com.payflow.common.seed.DataSeeder;
import com.payflow.iam.repository.UserRepository;
import com.payflow.organization.repository.OrganizationRepository;
import com.payflow.procurement.domain.PurchaseRequest;
import com.payflow.procurement.domain.PurchaseRequestItem;
import com.payflow.procurement.domain.PurchaseRequestStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds a few demo purchase requests for Acme in different states. */
@Component
public class PurchaseRequestSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(PurchaseRequestSeeder.class);
    private static final String ACME = "Acme Manufacturing Pvt Ltd";

    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final PurchaseRequestRepository repository;
    private final ApprovalService approvalService;

    public PurchaseRequestSeeder(OrganizationRepository organizationRepository, UserRepository userRepository,
                                 PurchaseRequestRepository repository, ApprovalService approvalService) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.repository = repository;
        this.approvalService = approvalService;
    }

    @Override
    public int order() {
        return 35; // after users, departments, approval rules
    }

    @Override
    public String name() {
        return "demo-purchase-requests";
    }

    @Override
    @Transactional
    public void seed() {
        UUID orgId = organizationRepository.findByNameIgnoreCase(ACME).map(o -> o.getId()).orElse(null);
        UUID requesterId = userRepository.findByEmailIgnoreCase("employee@demo.com").map(u -> u.getId()).orElse(null);
        if (orgId == null || requesterId == null) {
            return;
        }
        if (repository.findByOrganizationIdOrderByCreatedAtDesc(orgId, PageRequest.of(0, 1)).hasContent()) {
            return; // already seeded
        }

        // Small request (tier 1, single-step) — submitted.
        submitted(orgId, requesterId, "Stationery restock for Q3",
                List.of(item("A4 paper reams", 10, 280), item("Ballpoint pens (box)", 5, 300)));
        // Large request (tier 3, two-step) — submitted, awaiting manager + finance.
        submitted(orgId, requesterId, "Laptops for new engineering hires",
                List.of(item("Business Laptop 14\" i5", 2, 55000)));
        // Draft request.
        PurchaseRequest draft = base(orgId, requesterId, "Safety helmets for shop floor");
        draft.addItem(item("Safety Helmet (ISI)", 25, 350));
        draft.recomputeTotal();
        repository.save(draft);

        log.info("Demo purchase requests seeded (3).");
    }

    private void submitted(UUID orgId, UUID requesterId, String title, List<PurchaseRequestItem> items) {
        PurchaseRequest pr = base(orgId, requesterId, title);
        items.forEach(pr::addItem);
        pr.recomputeTotal();
        pr.setStatus(PurchaseRequestStatus.SUBMITTED);
        pr.setSubmittedAt(Instant.now());
        repository.save(pr);
        approvalService.buildSteps(PurchaseRequestService.ENTITY_TYPE, pr.getId(), orgId, pr.getTotalEstimate());
    }

    private PurchaseRequest base(UUID orgId, UUID requesterId, String title) {
        PurchaseRequest pr = new PurchaseRequest();
        pr.setOrganizationId(orgId);
        pr.setRequesterId(requesterId);
        pr.setTitle(title);
        pr.setStatus(PurchaseRequestStatus.DRAFT);
        return pr;
    }

    private PurchaseRequestItem item(String desc, int qty, long unit) {
        PurchaseRequestItem i = new PurchaseRequestItem();
        i.setDescription(desc);
        i.setQuantity(qty);
        i.setEstimatedUnitPrice(BigDecimal.valueOf(unit));
        i.setLineTotal(BigDecimal.valueOf(unit).multiply(BigDecimal.valueOf(qty)));
        return i;
    }
}
