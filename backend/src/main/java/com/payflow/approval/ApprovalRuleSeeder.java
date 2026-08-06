package com.payflow.approval;

import com.payflow.approval.domain.ApprovalRule;
import com.payflow.common.seed.DataSeeder;
import com.payflow.organization.repository.OrganizationRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the default approval tiers per demo org (PRD 9.5): under ₹10k manager only;
 * ₹10k–₹1L manager + procurement; above ₹1L manager + finance. Configurable rows.
 */
@Component
public class ApprovalRuleSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(ApprovalRuleSeeder.class);

    private record Tier(long min, Long max, String roles) {}

    private static final List<Tier> TIERS = List.of(
            new Tier(0, 10_000L, "APPROVER"),
            new Tier(10_000, 100_000L, "APPROVER,PROCUREMENT_OFFICER"),
            new Tier(100_000, null, "APPROVER,FINANCE_OFFICER"));

    private final OrganizationRepository organizationRepository;
    private final ApprovalRuleRepository ruleRepository;

    public ApprovalRuleSeeder(OrganizationRepository organizationRepository,
                              ApprovalRuleRepository ruleRepository) {
        this.organizationRepository = organizationRepository;
        this.ruleRepository = ruleRepository;
    }

    @Override
    public int order() {
        return 8; // after organizations (5), before purchase requests
    }

    @Override
    public String name() {
        return "approval-rules";
    }

    @Override
    @Transactional
    public void seed() {
        int created = 0;
        for (String orgName : List.of("Acme Manufacturing Pvt Ltd", "Globex Traders Pvt Ltd")) {
            UUID orgId = organizationRepository.findByNameIgnoreCase(orgName).map(o -> o.getId()).orElse(null);
            if (orgId == null || !ruleRepository.findByOrganizationId(orgId).isEmpty()) {
                continue;
            }
            for (Tier t : TIERS) {
                ApprovalRule rule = new ApprovalRule();
                rule.setOrganizationId(orgId);
                rule.setMinAmount(BigDecimal.valueOf(t.min()));
                rule.setMaxAmount(t.max() == null ? null : BigDecimal.valueOf(t.max()));
                rule.setApproverRoles(t.roles());
                ruleRepository.save(rule);
                created++;
            }
        }
        log.info("Approval rules seeded ({} new).", created);
    }
}
