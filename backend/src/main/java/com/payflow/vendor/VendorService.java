package com.payflow.vendor;

import com.payflow.common.dto.PageResponse;
import com.payflow.common.error.BusinessRuleException;
import com.payflow.common.error.ConflictException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.domain.VendorStatus;
import com.payflow.vendor.dto.VendorDtos.OnboardVendorRequest;
import com.payflow.vendor.dto.VendorDtos.VendorDto;
import com.payflow.vendor.repository.VendorRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Vendor onboarding, approval and listing — all scoped to the active tenant. */
@Service
public class VendorService {

    private final VendorRepository vendorRepository;

    public VendorService(VendorRepository vendorRepository) {
        this.vendorRepository = vendorRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<VendorDto> list(VendorStatus status, Pageable pageable) {
        UUID orgId = TenantContext.require();
        Page<Vendor> page = (status == null)
                ? vendorRepository.findByOrganizationId(orgId, pageable)
                : vendorRepository.findByOrganizationIdAndStatus(orgId, status, pageable);
        return PageResponse.from(page, page.map(VendorDto::from).getContent());
    }

    @Transactional(readOnly = true)
    public VendorDto get(UUID id) {
        return VendorDto.from(loadInTenant(id));
    }

    @Transactional
    public VendorDto onboard(OnboardVendorRequest request) {
        UUID orgId = TenantContext.require();
        if (vendorRepository.existsByOrganizationIdAndLegalNameIgnoreCase(orgId, request.legalName())) {
            throw new ConflictException("A vendor with this legal name already exists");
        }
        Vendor vendor = new Vendor();
        vendor.setOrganizationId(orgId);
        vendor.setLegalName(request.legalName());
        vendor.setDisplayName(request.displayName());
        vendor.setTaxId(request.taxId());
        vendor.setEmail(request.email());
        vendor.setPhone(request.phone());
        vendor.setCity(request.city());
        vendor.setStatus(VendorStatus.PENDING);
        return VendorDto.from(vendorRepository.save(vendor));
    }

    @Transactional
    public VendorDto approve(UUID id) {
        Vendor vendor = loadInTenant(id);
        if (vendor.getStatus() != VendorStatus.PENDING) {
            throw new BusinessRuleException("VENDOR_INVALID_TRANSITION",
                    "Only a PENDING vendor can be approved");
        }
        vendor.setStatus(VendorStatus.APPROVED);
        return VendorDto.from(vendor);
    }

    @Transactional
    public VendorDto reject(UUID id) {
        Vendor vendor = loadInTenant(id);
        if (vendor.getStatus() != VendorStatus.PENDING) {
            throw new BusinessRuleException("VENDOR_INVALID_TRANSITION",
                    "Only a PENDING vendor can be rejected");
        }
        vendor.setStatus(VendorStatus.REJECTED);
        return VendorDto.from(vendor);
    }

    private Vendor loadInTenant(UUID id) {
        UUID orgId = TenantContext.require();
        return vendorRepository.findByIdAndOrganizationId(id, orgId)
                .orElseThrow(() -> ResourceNotFoundException.of("Vendor", id));
    }
}
