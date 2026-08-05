package com.payflow.organization;

import com.payflow.common.seed.DataSeeder;
import com.payflow.iam.domain.User;
import com.payflow.iam.repository.UserRepository;
import com.payflow.organization.domain.MembershipStatus;
import com.payflow.organization.domain.Organization;
import com.payflow.organization.domain.OrganizationMember;
import com.payflow.organization.repository.OrganizationMemberRepository;
import com.payflow.organization.repository.OrganizationRepository;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Assigns demo users to demo organizations. admin@demo.com belongs to BOTH orgs (to
 * demo org switching); other users belong to exactly one (to demo tenant isolation).
 */
@Component
public class MembershipSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(MembershipSeeder.class);

    private static final String ACME = "Acme Manufacturing Pvt Ltd";
    private static final String GLOBEX = "Globex Traders Pvt Ltd";

    /** Organization name -> member emails. */
    private static final Map<String, List<String>> MEMBERSHIPS = Map.of(
            ACME, List.of("admin@demo.com", "orgadmin@demo.com", "procurement@demo.com",
                    "manager@demo.com", "employee@demo.com", "vendor@demo.com", "finance@demo.com",
                    "warehouse@demo.com", "logistics@demo.com", "auditor@demo.com"),
            GLOBEX, List.of("admin@demo.com", "globex.admin@demo.com"));

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;

    public MembershipSeeder(OrganizationRepository organizationRepository,
                            OrganizationMemberRepository memberRepository,
                            UserRepository userRepository) {
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
    }

    @Override
    public int order() {
        return 15; // after organizations (5) and users (10)
    }

    @Override
    public String name() {
        return "demo-memberships";
    }

    @Override
    @Transactional
    public void seed() {
        int created = 0;
        for (var entry : MEMBERSHIPS.entrySet()) {
            Organization org = organizationRepository.findByNameIgnoreCase(entry.getKey()).orElse(null);
            if (org == null) {
                continue;
            }
            for (String email : entry.getValue()) {
                User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
                if (user == null
                        || memberRepository.existsByOrganizationIdAndUserId(org.getId(), user.getId())) {
                    continue;
                }
                OrganizationMember member = new OrganizationMember();
                member.setOrganizationId(org.getId());
                member.setUser(user);
                member.setStatus(MembershipStatus.ACTIVE);
                memberRepository.save(member);
                created++;
            }
        }
        log.info("Demo memberships seeded ({} new).", created);
    }
}
