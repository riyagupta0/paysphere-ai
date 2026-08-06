package com.payflow.rfq;

import com.payflow.rfq.domain.Quotation;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuotationRepository extends JpaRepository<Quotation, UUID> {

    List<Quotation> findByRfqId(UUID rfqId);

    List<Quotation> findByRfqIdAndVendorId(UUID rfqId, UUID vendorId);

    Optional<Quotation> findByIdAndOrganizationId(UUID id, UUID organizationId);
}
