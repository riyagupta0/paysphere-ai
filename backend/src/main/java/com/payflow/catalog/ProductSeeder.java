package com.payflow.catalog;

import com.payflow.catalog.domain.Product;
import com.payflow.catalog.domain.ProductStatus;
import com.payflow.catalog.repository.CategoryRepository;
import com.payflow.catalog.repository.ProductRepository;
import com.payflow.common.seed.DataSeeder;
import com.payflow.organization.repository.OrganizationRepository;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds an approved product catalog per demo org (synthetic INR-priced items). */
@Component
public class ProductSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(ProductSeeder.class);

    private record P(String name, String categoryCode, long price, int tax, int moq, int lead, int warranty) {}

    private static final List<P> PRODUCTS = List.of(
            new P("Business Laptop 14\" Core i5", "IT_LAPTOPS", 55000, 18, 5, 10, 24),
            new P("Wireless Optical Mouse", "IT_HARDWARE", 450, 18, 20, 5, 6),
            new P("24-Port Gigabit Network Switch", "IT_NETWORK", 12000, 18, 2, 7, 12),
            new P("A4 Copier Paper (500 sheets)", "OFFICE_STATIONERY", 280, 12, 50, 3, 0),
            new P("Ballpoint Pens (pack of 50)", "OFFICE_STATIONERY", 300, 12, 20, 3, 0),
            new P("LED Panel Light 40W", "ELECTRONICS", 850, 18, 10, 7, 24),
            new P("Industrial Drill Machine 750W", "INDUSTRIAL", 8500, 18, 1, 14, 12),
            new P("Safety Helmet (ISI Certified)", "SAFETY", 350, 5, 25, 5, 0),
            new P("Corrugated Boxes (pack of 100)", "PACKAGING", 1200, 18, 10, 7, 0),
            new P("Stainless Steel Sheet 2mm", "RAW_MATERIALS", 4500, 18, 5, 21, 0),
            new P("Ergonomic Office Chair", "FURNITURE", 6500, 18, 2, 10, 12),
            new P("Hydraulic Oil 20L", "MRO", 2200, 18, 4, 7, 0),
            new P("Electronic Resistor Kit", "ELEC_COMPONENTS", 900, 18, 15, 6, 0),
            new P("Wireless Access Point", "IT_NETWORK", 6800, 18, 3, 9, 24));

    private final OrganizationRepository organizationRepository;
    private final VendorRepository vendorRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public ProductSeeder(OrganizationRepository organizationRepository, VendorRepository vendorRepository,
                         CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.organizationRepository = organizationRepository;
        this.vendorRepository = vendorRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public String name() {
        return "demo-products";
    }

    @Override
    @Transactional
    public void seed() {
        int created = 0;
        for (var org : List.of("Acme Manufacturing Pvt Ltd", "Globex Traders Pvt Ltd")) {
            UUID orgId = organizationRepository.findByNameIgnoreCase(org).map(o -> o.getId()).orElse(null);
            if (orgId == null) {
                continue;
            }
            List<Vendor> vendors = vendorRepository
                    .findByOrganizationId(orgId, PageRequest.of(0, 100)).getContent();
            if (vendors.isEmpty()) {
                continue;
            }
            String prefix = org.startsWith("Acme") ? "ACM" : "GLX";
            for (int i = 0; i < PRODUCTS.size(); i++) {
                P p = PRODUCTS.get(i);
                String sku = "%s-%04d".formatted(prefix, i + 1);
                if (productRepository.existsByOrganizationIdAndSkuIgnoreCase(orgId, sku)) {
                    continue;
                }
                Vendor vendor = vendors.get(i % vendors.size()); // round-robin
                UUID categoryId = categoryRepository.findByCode(p.categoryCode())
                        .map(c -> c.getId()).orElse(null);

                Product product = new Product();
                product.setOrganizationId(orgId);
                product.setVendorId(vendor.getId());
                product.setCategoryId(categoryId);
                product.setSku(sku);
                product.setName(p.name());
                product.setDescription(p.name() + " supplied by " + vendor.getDisplayName()
                        + ". Bulk B2B pricing available.");
                product.setPrice(BigDecimal.valueOf(p.price()));
                product.setTaxRate(BigDecimal.valueOf(p.tax()));
                product.setMoq(p.moq());
                product.setLeadTimeDays(p.lead());
                product.setWarrantyMonths(p.warranty());
                product.setStatus(ProductStatus.APPROVED);
                productRepository.save(product);
                created++;
            }
        }
        log.info("Demo products seeded ({} new).", created);
    }
}
