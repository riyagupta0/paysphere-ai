package com.payflow.procurement;

import com.payflow.procurement.domain.PurchaseRequest;
import com.payflow.procurement.domain.PurchaseRequestStatus;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PurchaseRequestRepository extends JpaRepository<PurchaseRequest, UUID> {

    Optional<PurchaseRequest> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Page<PurchaseRequest> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);

    Page<PurchaseRequest> findByOrganizationIdAndStatusOrderByCreatedAtDesc(
            UUID organizationId, PurchaseRequestStatus status, Pageable pageable);
}
