package com.payflow.order;

import com.payflow.audit.AuditService;
import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.order.domain.PurchaseOrder;
import com.payflow.order.domain.PurchaseOrderItem;
import com.payflow.order.domain.PurchaseOrderStatus;
import com.payflow.order.dto.PurchaseOrderDtos.CreatePurchaseOrderRequest;
import com.payflow.order.dto.PurchaseOrderDtos.PoDetail;
import com.payflow.order.dto.PurchaseOrderDtos.PoItemDto;
import com.payflow.order.dto.PurchaseOrderDtos.PoSummary;
import com.payflow.rfq.QuotationRepository;
import com.payflow.rfq.RfqRepository;
import com.payflow.rfq.domain.Quotation;
import com.payflow.rfq.domain.QuotationItem;
import com.payflow.rfq.domain.Rfq;
import com.payflow.rfq.domain.RfqItem;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.repository.VendorRepository;
import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Purchase-order lifecycle with an explicit state machine; can be generated from an awarded quotation. */
@Service
public class PurchaseOrderService {

    public static final String ENTITY_TYPE = "PURCHASE_ORDER";

    private final PurchaseOrderRepository repository;
    private final VendorRepository vendorRepository;
    private final RfqRepository rfqRepository;
    private final QuotationRepository quotationRepository;
    private final AuditService auditService;

    public PurchaseOrderService(PurchaseOrderRepository repository, VendorRepository vendorRepository,
                                RfqRepository rfqRepository, QuotationRepository quotationRepository,
                                AuditService auditService) {
        this.repository = repository;
        this.vendorRepository = vendorRepository;
        this.rfqRepository = rfqRepository;
        this.quotationRepository = quotationRepository;
        this.auditService = auditService;
    }

    @Transactional
    public PoDetail create(UUID userId, CreatePurchaseOrderRequest request) {
        UUID orgId = TenantContext.require();
        vendorRepository.findByIdAndOrganizationId(request.vendorId(), orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Vendor", request.vendorId()));
        PurchaseOrder po = newPo(orgId, userId, request.vendorId());
        po.setShipping(nz(request.shipping()));
        po.setNotes(request.notes());
        request.items().forEach(in -> {
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setProductId(in.productId());
            item.setDescription(in.description());
            item.setQuantity(in.quantity());
            item.setUnitPrice(in.unitPrice());
            item.setTaxRate(nz(in.taxRate()));
            item.setLineTotal(in.unitPrice().multiply(BigDecimal.valueOf(in.quantity())));
            po.addItem(item);
        });
        po.recomputeTotals();
        repository.save(po);
        auditService.record("PO_CREATED", ENTITY_TYPE, po.getId(), "Created " + po.getPoNumber());
        return detail(po);
    }

    @Transactional
    public PoDetail createFromQuotation(UUID userId, UUID rfqId, UUID quotationId) {
        UUID orgId = TenantContext.require();
        Rfq rfq = rfqRepository.findByIdAndOrganizationId(rfqId, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("RFQ", rfqId));
        Quotation quotation = quotationRepository.findByIdAndOrganizationId(quotationId, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Quotation", quotationId));
        if (!quotation.getRfqId().equals(rfqId)) {
            throw new BusinessRuleException("QUOTATION_MISMATCH", "Quotation does not belong to this RFQ");
        }
        Map<UUID, RfqItem> rfqItems = rfq.getItems().stream()
                .collect(Collectors.toMap(RfqItem::getId, Function.identity()));

        PurchaseOrder po = newPo(orgId, userId, quotation.getVendorId());
        po.setRfqId(rfqId);
        po.setQuotationId(quotationId);
        po.setShipping(quotation.getShipping());
        for (QuotationItem qi : quotation.getItems()) {
            RfqItem source = rfqItems.get(qi.getRfqItemId());
            int qty = source == null ? 1 : source.getQuantity();
            PurchaseOrderItem item = new PurchaseOrderItem();
            item.setDescription(source == null ? "Item" : source.getDescription());
            item.setProductId(source == null ? null : source.getProductId());
            item.setQuantity(qty);
            item.setUnitPrice(qi.getUnitPrice());
            item.setTaxRate(qi.getTaxRate());
            item.setLineTotal(qi.getLineTotal());
            po.addItem(item);
        }
        po.recomputeTotals();
        repository.save(po);
        auditService.record("PO_CREATED", ENTITY_TYPE, po.getId(),
                "Generated from RFQ " + rfq.getRfqNumber());
        return detail(po);
    }

    @Transactional(readOnly = true)
    public PageResponse<PoSummary> list(Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<PurchaseOrder> page = repository.findByOrganizationIdOrderByCreatedAtDesc(orgId, pageable);
        Map<UUID, String> names = vendorNames(page.getContent().stream().map(PurchaseOrder::getVendorId).toList());
        return PageResponse.from(page, page.map(po -> new PoSummary(po.getId(), po.getPoNumber(),
                po.getVendorId(), names.get(po.getVendorId()), po.getStatus().name(),
                po.getTotal(), po.getCurrency(), po.getCreatedAt())).getContent());
    }

    @Transactional(readOnly = true)
    public PoDetail get(UUID id) {
        return detail(load(id));
    }

    @Transactional
    public PoDetail submit(UUID id) { return transition(id, PurchaseOrderStatus.DRAFT, PurchaseOrderStatus.SUBMITTED, "PO_SUBMITTED"); }

    @Transactional
    public PoDetail approve(UUID id) { return transition(id, PurchaseOrderStatus.SUBMITTED, PurchaseOrderStatus.APPROVED, "PO_APPROVED"); }

    @Transactional
    public PoDetail send(UUID id) { return transition(id, PurchaseOrderStatus.APPROVED, PurchaseOrderStatus.SENT, "PO_SENT"); }

    @Transactional
    public PoDetail acknowledge(UUID id) { return transition(id, PurchaseOrderStatus.SENT, PurchaseOrderStatus.ACKNOWLEDGED, "PO_ACKNOWLEDGED"); }

    @Transactional
    public PoDetail cancel(UUID id) {
        PurchaseOrder po = load(id);
        if (po.getStatus() != PurchaseOrderStatus.DRAFT && po.getStatus() != PurchaseOrderStatus.SUBMITTED) {
            throw new BusinessRuleException("PO_INVALID_TRANSITION", "Only DRAFT or SUBMITTED POs can be cancelled");
        }
        po.setStatus(PurchaseOrderStatus.CANCELLED);
        auditService.record("PO_CANCELLED", ENTITY_TYPE, po.getId(), "Cancelled");
        return detail(po);
    }

    // ---- helpers ----

    private PoDetail transition(UUID id, PurchaseOrderStatus from, PurchaseOrderStatus to, String action) {
        PurchaseOrder po = load(id);
        if (po.getStatus() != from) {
            throw new BusinessRuleException("PO_INVALID_TRANSITION",
                    "Expected status " + from + " but was " + po.getStatus());
        }
        po.setStatus(to);
        auditService.record(action, ENTITY_TYPE, po.getId(), from + " -> " + to);
        return detail(po);
    }

    private PurchaseOrder newPo(UUID orgId, UUID userId, UUID vendorId) {
        PurchaseOrder po = new PurchaseOrder();
        po.setOrganizationId(orgId);
        po.setCreatedBy(userId);
        po.setVendorId(vendorId);
        po.setPoNumber("PO-%05d".formatted(repository.countByOrganizationId(orgId) + 1));
        po.setStatus(PurchaseOrderStatus.DRAFT);
        return po;
    }

    private PurchaseOrder load(UUID id) {
        UUID orgId = TenantContext.require();
        return repository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("PurchaseOrder", id));
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private Map<UUID, String> vendorNames(java.util.List<UUID> ids) {
        return vendorRepository.findAllById(ids).stream()
                .collect(Collectors.toMap(Vendor::getId, Vendor::getDisplayName));
    }

    private PoDetail detail(PurchaseOrder po) {
        String vendorName = vendorRepository.findById(po.getVendorId()).map(Vendor::getDisplayName).orElse(null);
        var items = po.getItems().stream()
                .map(i -> new PoItemDto(i.getId(), i.getProductId(), i.getDescription(), i.getQuantity(),
                        i.getReceivedQty(), i.getUnitPrice(), i.getTaxRate(), i.getLineTotal()))
                .toList();
        return new PoDetail(po.getId(), po.getPoNumber(), po.getVendorId(), vendorName, po.getStatus().name(),
                po.getSubtotal(), po.getTax(), po.getShipping(), po.getTotal(), po.getCurrency(),
                po.getNotes(), po.getRfqId(), po.getQuotationId(), po.getCreatedAt(), items);
    }
}
