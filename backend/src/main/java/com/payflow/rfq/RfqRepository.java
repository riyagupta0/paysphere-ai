package com.payflow.rfq;

import com.payflow.rfq.domain.Rfq;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RfqRepository extends JpaRepository<Rfq, UUID> {

    Optional<Rfq> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Page<Rfq> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);

    long countByOrganizationId(UUID organizationId);
}
