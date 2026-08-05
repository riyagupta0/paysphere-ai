package com.payflow.vendor;

import com.payflow.common.seed.DataSeeder;
import com.payflow.organization.repository.OrganizationRepository;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.domain.VendorStatus;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds approved demo vendors (synthetic Indian B2B suppliers) for each demo org. */
@Component
public class VendorSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(VendorSeeder.class);

    private record V(String legalName, String displayName, String taxId, String email,
                     String phone, String city, double rating, double onTime, double quality, int respHrs) {}

    private static final List<V> VENDORS = List.of(
            new V("Surya Tech Distributors Pvt Ltd", "Surya Tech", "27ABCDS1234F1Z5", "sales@suryatech.test", "+91-9820011111", "Mumbai", 4.6, 96.5, 92.0, 4),
            new V("Meghna Industrial Works", "Meghna Industrial", "24MEGHN5678K2Z1", "info@meghna.test", "+91-9898022222", "Ahmedabad", 4.2, 90.0, 88.5, 8),
            new V("Kaveri Office Mart", "Kaveri Office", "29KAVER9012L3Z8", "orders@kaveri.test", "+91-9845033333", "Bengaluru", 4.8, 98.0, 95.0, 3),
            new V("Ashoka Safety Systems", "Ashoka Safety", "07ASHOK3456M4Z2", "contact@ashokasafety.test", "+91-9811044444", "New Delhi", 4.0, 87.5, 85.0, 12),
            new V("Nimbus Packaging Co", "Nimbus Packaging", "33NIMBU7890N5Z6", "hello@nimbuspack.test", "+91-9840055555", "Chennai", 4.4, 93.0, 90.0, 6),
            new V("Vidyut Electronics Traders", "Vidyut Electronics", "36VIDYU2345P6Z3", "sales@vidyut.test", "+91-9391066666", "Hyderabad", 4.1, 89.0, 86.0, 10));

    private final OrganizationRepository organizationRepository;
    private final VendorRepository vendorRepository;

    public VendorSeeder(OrganizationRepository organizationRepository, VendorRepository vendorRepository) {
        this.organizationRepository = organizationRepository;
        this.vendorRepository = vendorRepository;
    }

    @Override
    public int order() {
        return 25;
    }

    @Override
    public String name() {
        return "demo-vendors";
    }

    @Override
    @Transactional
    public void seed() {
        int created = 0;
        for (String orgName : List.of("Acme Manufacturing Pvt Ltd", "Globex Traders Pvt Ltd")) {
            UUID orgId = organizationRepository.findByNameIgnoreCase(orgName)
                    .map(o -> o.getId()).orElse(null);
            if (orgId == null) {
                continue;
            }
            // Globex gets a smaller subset to keep the two tenants visibly different.
            int limit = orgName.startsWith("Acme") ? VENDORS.size() : 3;
            for (V v : VENDORS.subList(0, limit)) {
                if (vendorRepository.existsByOrganizationIdAndLegalNameIgnoreCase(orgId, v.legalName())) {
                    continue;
                }
                Vendor vendor = new Vendor();
                vendor.setOrganizationId(orgId);
                vendor.setLegalName(v.legalName());
                vendor.setDisplayName(v.displayName());
                vendor.setTaxId(v.taxId());
                vendor.setEmail(v.email());
                vendor.setPhone(v.phone());
                vendor.setCity(v.city());
                vendor.setStatus(VendorStatus.APPROVED);
                vendor.setRating(BigDecimal.valueOf(v.rating()));
                vendor.setOnTimeDeliveryRate(BigDecimal.valueOf(v.onTime()));
                vendor.setQualityScore(BigDecimal.valueOf(v.quality()));
                vendor.setResponseTimeHours(v.respHrs());
                vendorRepository.save(vendor);
                created++;
            }
        }
        log.info("Demo vendors seeded ({} new).", created);
    }
}
