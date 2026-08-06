package com.payflow.rfq;

import com.payflow.audit.AuditService;
import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.rfq.domain.Quotation;
import com.payflow.rfq.domain.QuotationItem;
import com.payflow.rfq.domain.QuotationStatus;
import com.payflow.rfq.domain.Rfq;
import com.payflow.rfq.domain.RfqItem;
import com.payflow.rfq.domain.RfqStatus;
import com.payflow.rfq.domain.RfqVendor;
import com.payflow.rfq.dto.RfqDtos.CompareRow;
import com.payflow.rfq.dto.RfqDtos.CreateRfqRequest;
import com.payflow.rfq.dto.RfqDtos.InvitedVendorDto;
import com.payflow.rfq.dto.RfqDtos.QuotationDto;
import com.payflow.rfq.dto.RfqDtos.QuotationLineDto;
import com.payflow.rfq.dto.RfqDtos.RfqDetail;
import com.payflow.rfq.dto.RfqDtos.RfqItemDto;
import com.payflow.rfq.dto.RfqDtos.RfqSummary;
import com.payflow.rfq.dto.RfqDtos.SubmitQuotationRequest;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** RFQ lifecycle, vendor invitations, versioned quotations and comparison. */
@Service
public class RfqService {

    public static final String ENTITY_TYPE = "RFQ";

    private final RfqRepository rfqRepository;
    private final QuotationRepository quotationRepository;
    private final VendorRepository vendorRepository;
    private final AuditService auditService;

    public RfqService(RfqRepository rfqRepository, QuotationRepository quotationRepository,
                      VendorRepository vendorRepository, AuditService auditService) {
        this.rfqRepository = rfqRepository;
        this.quotationRepository = quotationRepository;
        this.vendorRepository = vendorRepository;
        this.auditService = auditService;
    }

    @Transactional
    public RfqDetail create(UUID userId, CreateRfqRequest request) {
        UUID orgId = TenantContext.require();
        Rfq rfq = new Rfq();
        rfq.setOrganizationId(orgId);
        rfq.setRfqNumber("RFQ-%05d".formatted(rfqRepository.countByOrganizationId(orgId) + 1));
        rfq.setTitle(request.title());
        rfq.setDeliveryLocation(request.deliveryLocation());
        rfq.setNotes(request.notes());
        rfq.setDueAt(request.dueAt());
        rfq.setCreatedBy(userId);
        rfq.setStatus(RfqStatus.DRAFT);
        request.items().forEach(in -> {
            RfqItem item = new RfqItem();
            item.setProductId(in.productId());
            item.setDescription(in.description());
            item.setQuantity(in.quantity());
            item.setTargetPrice(in.targetPrice());
            rfq.addItem(item);
        });
        rfqRepository.save(rfq);
        auditService.record("RFQ_CREATED", ENTITY_TYPE, rfq.getId(), "Created " + rfq.getRfqNumber());
        return detail(rfq);
    }

    @Transactional(readOnly = true)
    public PageResponse<RfqSummary> list(Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<Rfq> page = rfqRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId, pageable);
        return PageResponse.from(page, page.map(r -> new RfqSummary(
                r.getId(), r.getRfqNumber(), r.getTitle(), r.getStatus().name(),
                r.getItems().size(), r.getVendors().size(), r.getCreatedAt())).getContent());
    }

    @Transactional(readOnly = true)
    public RfqDetail get(UUID id) {
        return detail(load(id));
    }

    @Transactional
    public RfqDetail invite(UUID id, List<UUID> vendorIds) {
        Rfq rfq = load(id);
        if (rfq.getStatus() != RfqStatus.DRAFT && rfq.getStatus() != RfqStatus.PUBLISHED) {
            throw new BusinessRuleException("RFQ_INVALID_TRANSITION", "Can only invite vendors while DRAFT or PUBLISHED");
        }
        UUID orgId = rfq.getOrganizationId();
        var already = rfq.getVendors().stream().map(RfqVendor::getVendorId).collect(Collectors.toSet());
        for (UUID vendorId : vendorIds) {
            vendorRepository.findByIdAndOrganizationId(vendorId, orgId)
                    .orElseThrow(() -> ResourceNotFoundException.of("Vendor", vendorId));
            if (already.add(vendorId)) {
                RfqVendor rv = new RfqVendor();
                rv.setVendorId(vendorId);
                rfq.addVendor(rv);
            }
        }
        return detail(rfq);
    }

    @Transactional
    public RfqDetail publish(UUID id) {
        Rfq rfq = load(id);
        if (rfq.getStatus() != RfqStatus.DRAFT) {
            throw new BusinessRuleException("RFQ_INVALID_TRANSITION", "Only a DRAFT RFQ can be published");
        }
        if (rfq.getItems().isEmpty() || rfq.getVendors().isEmpty()) {
            throw new BusinessRuleException("RFQ_INCOMPLETE", "Add at least one item and one vendor before publishing");
        }
        rfq.setStatus(RfqStatus.PUBLISHED);
        auditService.record("RFQ_PUBLISHED", ENTITY_TYPE, rfq.getId(), "Published " + rfq.getRfqNumber());
        return detail(rfq);
    }

    @Transactional
    public QuotationDto submitQuotation(UUID rfqId, SubmitQuotationRequest request) {
        Rfq rfq = load(rfqId);
        if (rfq.getStatus() != RfqStatus.PUBLISHED) {
            throw new BusinessRuleException("RFQ_NOT_OPEN", "Quotations can only be submitted to a PUBLISHED RFQ");
        }
        boolean invited = rfq.getVendors().stream().anyMatch(v -> v.getVendorId().equals(request.vendorId()));
        if (!invited) {
            throw new BusinessRuleException("VENDOR_NOT_INVITED", "This vendor was not invited to the RFQ");
        }
        Map<UUID, Integer> quantities = rfq.getItems().stream()
                .collect(Collectors.toMap(RfqItem::getId, RfqItem::getQuantity));

        // Supersede any prior active quotation from this vendor.
        List<Quotation> prior = quotationRepository.findByRfqIdAndVendorId(rfqId, request.vendorId());
        int nextVersion = 1;
        for (Quotation q : prior) {
            nextVersion = Math.max(nextVersion, q.getVersion() + 1);
            if (q.getStatus() == QuotationStatus.SUBMITTED) {
                q.setStatus(QuotationStatus.SUPERSEDED);
            }
        }

        Quotation quotation = new Quotation();
        quotation.setOrganizationId(rfq.getOrganizationId());
        quotation.setRfqId(rfqId);
        quotation.setVendorId(request.vendorId());
        quotation.setVersion(nextVersion);
        quotation.setShipping(nz(request.shipping()));
        quotation.setValidUntil(request.validUntil());
        quotation.setNotes(request.notes());

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;
        for (var line : request.lines()) {
            Integer qty = quantities.get(line.rfqItemId());
            if (qty == null) {
                throw new BusinessRuleException("INVALID_RFQ_ITEM", "Quotation line references an unknown RFQ item");
            }
            BigDecimal lineTotal = line.unitPrice().multiply(BigDecimal.valueOf(qty)).subtract(nz(line.discount()));
            if (lineTotal.signum() < 0) {
                lineTotal = BigDecimal.ZERO;
            }
            BigDecimal lineTax = lineTotal.multiply(nz(line.taxRate())).divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
            subtotal = subtotal.add(lineTotal);
            taxTotal = taxTotal.add(lineTax);

            QuotationItem qi = new QuotationItem();
            qi.setRfqItemId(line.rfqItemId());
            qi.setUnitPrice(line.unitPrice());
            qi.setDiscount(nz(line.discount()));
            qi.setTaxRate(nz(line.taxRate()));
            qi.setLeadDays(line.leadDays());
            qi.setLineTotal(lineTotal);
            quotation.addItem(qi);
        }
        quotation.setSubtotal(subtotal);
        quotation.setTax(taxTotal);
        quotation.setTotal(subtotal.add(taxTotal).add(quotation.getShipping()));
        quotationRepository.save(quotation);

        rfq.getVendors().stream()
                .filter(v -> v.getVendorId().equals(request.vendorId()))
                .findFirst()
                .ifPresent(v -> v.setStatus(RfqVendor.InviteStatus.RESPONDED));

        auditService.record("QUOTATION_SUBMITTED", ENTITY_TYPE, rfqId,
                "Quotation v" + nextVersion + " received");
        return toQuotationDto(quotation, vendorName(quotation.getVendorId()));
    }

    @Transactional(readOnly = true)
    public List<CompareRow> compare(UUID rfqId) {
        Rfq rfq = load(rfqId);
        List<Quotation> active = quotationRepository.findByRfqId(rfqId).stream()
                .filter(q -> q.getStatus() == QuotationStatus.SUBMITTED || q.getStatus() == QuotationStatus.ACCEPTED)
                .toList();
        Map<UUID, Vendor> vendors = vendorRepository.findAllById(
                        active.stream().map(Quotation::getVendorId).distinct().toList()).stream()
                .collect(Collectors.toMap(Vendor::getId, v -> v));

        BigDecimal lowest = active.stream().map(Quotation::getTotal).min(Comparator.naturalOrder()).orElse(null);
        return active.stream()
                .sorted(Comparator.comparing(Quotation::getTotal))
                .map(q -> {
                    Vendor v = vendors.get(q.getVendorId());
                    int maxLead = q.getItems().stream().mapToInt(QuotationItem::getLeadDays).max().orElse(0);
                    return new CompareRow(q.getId(), q.getVendorId(),
                            v == null ? null : v.getDisplayName(),
                            v == null ? null : v.getRating(),
                            v == null ? null : v.getOnTimeDeliveryRate(),
                            q.getSubtotal(), q.getTax(), q.getShipping(), q.getTotal(), maxLead,
                            lowest != null && q.getTotal().compareTo(lowest) == 0);
                })
                .toList();
    }

    @Transactional
    public RfqDetail award(UUID rfqId, UUID quotationId) {
        Rfq rfq = load(rfqId);
        if (rfq.getStatus() != RfqStatus.PUBLISHED) {
            throw new BusinessRuleException("RFQ_INVALID_TRANSITION", "Only a PUBLISHED RFQ can be awarded");
        }
        List<Quotation> all = quotationRepository.findByRfqId(rfqId);
        Quotation winner = all.stream().filter(q -> q.getId().equals(quotationId)).findFirst()
                .orElseThrow(() -> ResourceNotFoundException.of("Quotation", quotationId));
        all.forEach(q -> q.setStatus(q.getId().equals(quotationId)
                ? QuotationStatus.ACCEPTED : QuotationStatus.REJECTED));
        rfq.setStatus(RfqStatus.AWARDED);
        auditService.record("RFQ_AWARDED", ENTITY_TYPE, rfqId,
                "Awarded to vendor " + vendorName(winner.getVendorId()));
        return detail(rfq);
    }

    // ---- helpers ----

    private Rfq load(UUID id) {
        UUID orgId = TenantContext.require();
        return rfqRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("RFQ", id));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private String vendorName(UUID vendorId) {
        return vendorRepository.findById(vendorId).map(Vendor::getDisplayName).orElse(null);
    }

    private RfqDetail detail(Rfq rfq) {
        Map<UUID, String> vendorNames = vendorRepository.findAllById(
                        rfq.getVendors().stream().map(RfqVendor::getVendorId).toList()).stream()
                .collect(Collectors.toMap(Vendor::getId, Vendor::getDisplayName));
        List<RfqItemDto> items = rfq.getItems().stream()
                .map(i -> new RfqItemDto(i.getId(), i.getProductId(), i.getDescription(), i.getQuantity(), i.getTargetPrice()))
                .toList();
        List<InvitedVendorDto> vendors = rfq.getVendors().stream()
                .map(v -> new InvitedVendorDto(v.getVendorId(), vendorNames.get(v.getVendorId()), v.getStatus().name()))
                .toList();
        List<QuotationDto> quotations = quotationRepository.findByRfqId(rfq.getId()).stream()
                .map(q -> toQuotationDto(q, vendorName(q.getVendorId())))
                .toList();
        return new RfqDetail(rfq.getId(), rfq.getRfqNumber(), rfq.getTitle(), rfq.getStatus().name(),
                rfq.getDeliveryLocation(), rfq.getNotes(), rfq.getDueAt(), rfq.getCreatedAt(),
                items, vendors, quotations);
    }

    private QuotationDto toQuotationDto(Quotation q, String vendorName) {
        List<QuotationLineDto> lines = q.getItems().stream()
                .map(i -> new QuotationLineDto(i.getRfqItemId(), i.getUnitPrice(), i.getDiscount(),
                        i.getTaxRate(), i.getLeadDays(), i.getLineTotal()))
                .toList();
        return new QuotationDto(q.getId(), q.getVendorId(), vendorName, q.getVersion(), q.getStatus().name(),
                q.getSubtotal(), q.getTax(), q.getShipping(), q.getTotal(), q.getCurrency(), lines);
    }
}
