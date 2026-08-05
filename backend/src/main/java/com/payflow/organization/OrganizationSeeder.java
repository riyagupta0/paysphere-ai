package com.payflow.organization;

import com.payflow.common.seed.DataSeeder;
import com.payflow.organization.domain.Department;
import com.payflow.organization.domain.Organization;
import com.payflow.organization.repository.DepartmentRepository;
import com.payflow.organization.repository.OrganizationRepository;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds two demo organizations (for multi-tenant demos) with a few departments each. */
@Component
public class OrganizationSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(OrganizationSeeder.class);

    /** Org name -> department names. */
    static final Map<String, List<String>> DEMO_ORGS = Map.of(
            "Acme Manufacturing Pvt Ltd", List.of("Procurement", "Finance", "Warehouse", "Operations"),
            "Globex Traders Pvt Ltd", List.of("Procurement", "Sales"));

    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;

    public OrganizationSeeder(OrganizationRepository organizationRepository,
                              DepartmentRepository departmentRepository) {
        this.organizationRepository = organizationRepository;
        this.departmentRepository = departmentRepository;
    }

    @Override
    public int order() {
        return 5; // before users (10) and memberships (15)
    }

    @Override
    public String name() {
        return "demo-organizations";
    }

    @Override
    @Transactional
    public void seed() {
        DEMO_ORGS.forEach((orgName, departments) -> {
            Organization org = organizationRepository.findByNameIgnoreCase(orgName)
                    .orElseGet(() -> {
                        Organization o = new Organization();
                        o.setName(orgName);
                        o.setLegalName(orgName);
                        return organizationRepository.save(o);
                    });
            for (String dept : departments) {
                if (!departmentRepository.existsByOrganizationIdAndNameIgnoreCase(org.getId(), dept)) {
                    Department d = new Department();
                    d.setOrganizationId(org.getId());
                    d.setName(dept);
                    departmentRepository.save(d);
                }
            }
        });
        log.info("Demo organizations seeded ({} orgs).", DEMO_ORGS.size());
    }
}
