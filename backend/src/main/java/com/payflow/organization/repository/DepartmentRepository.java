package com.payflow.organization.repository;

import com.payflow.organization.domain.Department;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    // Always tenant-scoped — callers pass the active tenant from TenantContext.
    List<Department> findByOrganizationIdOrderByName(UUID organizationId);

    boolean existsByOrganizationIdAndNameIgnoreCase(UUID organizationId, String name);
}
