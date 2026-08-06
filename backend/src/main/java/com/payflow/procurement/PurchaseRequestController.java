package com.payflow.procurement;

import com.payflow.auth.AuthPrincipal;
import com.payflow.common.dto.PageResponse;
import com.payflow.procurement.domain.PurchaseRequestStatus;
import com.payflow.procurement.dto.PurchaseRequestDtos.CreatePurchaseRequestRequest;
import com.payflow.procurement.dto.PurchaseRequestDtos.PurchaseRequestDetail;
import com.payflow.procurement.dto.PurchaseRequestDtos.PurchaseRequestSummary;
import com.payflow.procurement.dto.PurchaseRequestDtos.RejectRequest;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/purchase-requests")
@Tag(name = "Purchase Requests")
@SecurityRequirement(name = "bearer-jwt")
public class PurchaseRequestController {

    private final PurchaseRequestService service;

    public PurchaseRequestController(PurchaseRequestService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "List purchase requests (optionally by status)")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_CREATE') or hasAuthority('PURCHASE_REQUEST_APPROVE')")
    public PageResponse<PurchaseRequestSummary> list(@RequestParam(required = false) PurchaseRequestStatus status,
                                                     Pageable pageable) {
        return service.list(status, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Purchase request details (items + approval chain)")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_CREATE') or hasAuthority('PURCHASE_REQUEST_APPROVE')")
    public PurchaseRequestDetail get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Create a purchase request (DRAFT)")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_CREATE')")
    public PurchaseRequestDetail create(@AuthenticationPrincipal AuthPrincipal principal,
                                        @Valid @RequestBody CreatePurchaseRequestRequest request) {
        return service.create(principal.id(), request);
    }

    @PostMapping("/{id}/submit")
    @Operation(summary = "Submit a purchase request for approval")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_CREATE')")
    public PurchaseRequestDetail submit(@PathVariable UUID id) {
        return service.submit(id);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve the current approval step")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_APPROVE')")
    public PurchaseRequestDetail approve(@AuthenticationPrincipal AuthPrincipal principal,
                                         @PathVariable UUID id) {
        return service.approve(id, principal.id());
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject the request (reason required)")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_REJECT')")
    public PurchaseRequestDetail reject(@AuthenticationPrincipal AuthPrincipal principal,
                                        @PathVariable UUID id, @Valid @RequestBody RejectRequest request) {
        return service.reject(id, principal.id(), request.reason());
    }

    @PostMapping("/{id}/cancel")
    @Operation(summary = "Cancel a DRAFT or SUBMITTED request")
    @PreAuthorize("hasAuthority('PURCHASE_REQUEST_CREATE')")
    public PurchaseRequestDetail cancel(@PathVariable UUID id) {
        return service.cancel(id);
    }
}
