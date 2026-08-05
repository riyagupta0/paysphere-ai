package com.payflow.vendor;

import com.payflow.common.dto.PageResponse;
import com.payflow.vendor.domain.VendorStatus;
import com.payflow.vendor.dto.VendorDtos.OnboardVendorRequest;
import com.payflow.vendor.dto.VendorDtos.VendorDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/vendors")
@Tag(name = "Vendors")
@SecurityRequirement(name = "bearer-jwt")
public class VendorController {

    private final VendorService vendorService;

    public VendorController(VendorService vendorService) {
        this.vendorService = vendorService;
    }

    @GetMapping
    @Operation(summary = "List vendors in the active organization")
    @PreAuthorize("hasAuthority('VENDOR_VIEW')")
    public PageResponse<VendorDto> list(@RequestParam(required = false) VendorStatus status,
                                        Pageable pageable) {
        return vendorService.list(status, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Vendor details")
    @PreAuthorize("hasAuthority('VENDOR_VIEW')")
    public VendorDto get(@PathVariable UUID id) {
        return vendorService.get(id);
    }

    @PostMapping
    @Operation(summary = "Onboard a vendor (status PENDING)")
    @PreAuthorize("hasAuthority('VENDOR_CREATE')")
    public VendorDto onboard(@Valid @RequestBody OnboardVendorRequest request) {
        return vendorService.onboard(request);
    }

    @PostMapping("/{id}/approve")
    @Operation(summary = "Approve a pending vendor")
    @PreAuthorize("hasAuthority('VENDOR_APPROVE')")
    public VendorDto approve(@PathVariable UUID id) {
        return vendorService.approve(id);
    }

    @PostMapping("/{id}/reject")
    @Operation(summary = "Reject a pending vendor")
    @PreAuthorize("hasAuthority('VENDOR_APPROVE')")
    public VendorDto reject(@PathVariable UUID id) {
        return vendorService.reject(id);
    }
}
