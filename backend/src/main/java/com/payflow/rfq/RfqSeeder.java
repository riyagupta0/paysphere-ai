package com.payflow.rfq;

import com.payflow.common.seed.DataSeeder;
import com.payflow.organization.repository.OrganizationRepository;
import com.payflow.rfq.domain.Quotation;
import com.payflow.rfq.domain.QuotationItem;
import com.payflow.rfq.domain.Rfq;
import com.payflow.rfq.domain.RfqItem;
import com.payflow.rfq.domain.RfqStatus;
import com.payflow.rfq.domain.RfqVendor;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds one published RFQ for Acme with three competing quotations (for compare demo). */
@Component
public class RfqSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(RfqSeeder.class);
    private static final String ACME = "Acme Manufacturing Pvt Ltd";

    private final OrganizationRepository organizationRepository;
    private final VendorRepository vendorRepository;
    private final RfqRepository rfqRepository;
    private final QuotationRepository quotationRepository;

    public RfqSeeder(OrganizationRepository organizationRepository, VendorRepository vendorRepository,
                     RfqRepository rfqRepository, QuotationRepository quotationRepository) {
        this.organizationRepository = organizationRepository;
        this.vendorRepository = vendorRepository;
        this.rfqRepository = rfqRepository;
        this.quotationRepository = quotationRepository;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public String name() {
        return "demo-rfqs";
    }

    @Override
    @Transactional
    public void seed() {
        UUID orgId = organizationRepository.findByNameIgnoreCase(ACME).map(o -> o.getId()).orElse(null);
        if (orgId == null || rfqRepository.countByOrganizationId(orgId) > 0) {
            return;
        }
        List<Vendor> vendors = vendorRepository.findByOrganizationId(orgId, PageRequest.of(0, 3)).getContent();
        if (vendors.size() < 3) {
            return;
        }

        Rfq rfq = new Rfq();
        rfq.setOrganizationId(orgId);
        rfq.setRfqNumber("RFQ-00001");
        rfq.setTitle("Q3 IT hardware procurement");
        rfq.setDeliveryLocation("Mumbai warehouse");
        rfq.setStatus(RfqStatus.PUBLISHED);
        RfqItem laptops = item("Business laptops (Core i5)", 10);
        RfqItem monitors = item("24\" LED monitors", 10);
        rfq.addItem(laptops);
        rfq.addItem(monitors);
        vendors.forEach(v -> {
            RfqVendor rv = new RfqVendor();
            rv.setVendorId(v.getId());
            rv.setStatus(RfqVendor.InviteStatus.RESPONDED);
            rfq.addVendor(rv);
        });
        rfqRepository.save(rfq);

        // Three quotations with different unit prices so comparison shows a clear winner.
        long[][] pricing = {{52000, 8500}, {54000, 8000}, {51000, 9000}};
        int[] leads = {10, 7, 14};
        for (int i = 0; i < 3; i++) {
            quote(orgId, rfq, vendors.get(i).getId(),
                    laptops, pricing[i][0], monitors, pricing[i][1], leads[i]);
        }
        log.info("Demo RFQ seeded (1 published, 3 quotations).");
    }

    private RfqItem item(String desc, int qty) {
        RfqItem i = new RfqItem();
        i.setDescription(desc);
        i.setQuantity(qty);
        return i;
    }

    private void quote(UUID orgId, Rfq rfq, UUID vendorId, RfqItem a, long unitA,
                       RfqItem b, long unitB, int lead) {
        Quotation q = new Quotation();
        q.setOrganizationId(orgId);
        q.setRfqId(rfq.getId());
        q.setVendorId(vendorId);
        q.setShipping(BigDecimal.valueOf(1500));
        line(q, a, unitA, lead);
        line(q, b, unitB, lead);
        BigDecimal sub = q.getItems().stream().map(QuotationItem::getLineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal taxTotal = q.getItems().stream()
                .map(it -> it.getLineTotal().multiply(it.getTaxRate())
                        .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        q.setSubtotal(sub);
        q.setTax(taxTotal);
        q.setTotal(sub.add(taxTotal).add(q.getShipping()));
        quotationRepository.save(q);
    }

    private void line(Quotation q, RfqItem item, long unit, int lead) {
        QuotationItem qi = new QuotationItem();
        qi.setRfqItemId(item.getId());
        qi.setUnitPrice(BigDecimal.valueOf(unit));
        qi.setTaxRate(BigDecimal.valueOf(18));
        qi.setLeadDays(lead);
        qi.setLineTotal(BigDecimal.valueOf(unit).multiply(BigDecimal.valueOf(item.getQuantity())));
        q.addItem(qi);
    }
}
