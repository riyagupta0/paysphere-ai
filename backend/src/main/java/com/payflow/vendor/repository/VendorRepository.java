package com.payflow.vendor.repository;

import com.payflow.vendor.domain.Vendor;
import com.payflow.vendor.domain.VendorStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VendorRepository extends JpaRepository<Vendor, UUID> {

    Page<Vendor> findByOrganizationId(UUID organizationId, Pageable pageable);

    Page<Vendor> findByOrganizationIdAndStatus(UUID organizationId, VendorStatus status, Pageable pageable);

    Optional<Vendor> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByOrganizationIdAndLegalNameIgnoreCase(UUID organizationId, String legalName);
}
