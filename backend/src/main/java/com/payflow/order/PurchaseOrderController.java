package com.payflow.order;

import com.payflow.auth.AuthPrincipal;
import com.payflow.common.dto.PageResponse;
import com.payflow.order.dto.PurchaseOrderDtos.CreateFromQuotationRequest;
import com.payflow.order.dto.PurchaseOrderDtos.CreatePurchaseOrderRequest;
import com.payflow.order.dto.PurchaseOrderDtos.PoDetail;
import com.payflow.order.dto.PurchaseOrderDtos.PoSummary;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/purchase-orders")
@Tag(name = "Purchase Orders")
@SecurityRequirement(name = "bearer-jwt")
public class PurchaseOrderController {

    private final PurchaseOrderService service;

    public PurchaseOrderController(PurchaseOrderService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List purchase orders")
    @PreAuthorize("hasAuthority('PO_VIEW')")
    public PageResponse<PoSummary> list(Pageable pageable) {
        return service.list(pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Purchase order details")
    @PreAuthorize("hasAuthority('PO_VIEW')")
    public PoDetail get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a purchase order (DRAFT)")
    @PreAuthorize("hasAuthority('PO_CREATE')")
    public PoDetail create(@AuthenticationPrincipal AuthPrincipal principal,
                           @Valid @RequestBody CreatePurchaseOrderRequest request) {
        return service.create(principal.id(), request);
    }

    @PostMapping("/from-quotation")
    @Operation(summary = "Generate a purchase order from an awarded quotation")
    @PreAuthorize("hasAuthority('PO_CREATE')")
    public PoDetail createFromQuotation(@AuthenticationPrincipal AuthPrincipal principal,
                                        @Valid @RequestBody CreateFromQuotationRequest request) {
        return service.createFromQuotation(principal.id(), request.rfqId(), request.quotationId());
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('PO_CREATE')")
    public PoDetail submit(@PathVariable UUID id) {
        return service.submit(id);
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('PO_APPROVE')")
    public PoDetail approve(@PathVariable UUID id) {
        return service.approve(id);
    }

    @PostMapping("/{id}/send")
    @PreAuthorize("hasAuthority('PO_APPROVE')")
    public PoDetail send(@PathVariable UUID id) {
        return service.send(id);
    }

    @PostMapping("/{id}/acknowledge")
    @PreAuthorize("hasAuthority('PO_APPROVE')")
    public PoDetail acknowledge(@PathVariable UUID id) {
        return service.acknowledge(id);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('PO_CANCEL')")
    public PoDetail cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }
}
