package com.payflow.organization;

import com.payflow.common.error.ConflictException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.common.tenant.TenantContext;
import com.payflow.organization.domain.Department;
import com.payflow.organization.domain.Organization;
import com.payflow.organization.dto.OrganizationDtos.DepartmentDto;
import com.payflow.organization.dto.OrganizationDtos.OrganizationDto;
import com.payflow.organization.repository.DepartmentRepository;
import com.payflow.organization.repository.OrganizationRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Organization + department operations. Every department query/mutation is scoped to
 * the active tenant taken from {@link TenantContext} — a client can never read or
 * write another organization's departments.
 */
@Service
public class OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;

    public OrganizationService(OrganizationRepository organizationRepository,
                               DepartmentRepository departmentRepository) {
        this.organizationRepository = organizationRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public OrganizationDto current() {
        UUID orgId = TenantContext.require();
        return organizationRepository.findById(orgId)
                .map(OrganizationDto::from)
                .orElseThrow(() -> ResourceNotFoundException.of("Organization", orgId));
    }

    @Transactional(readOnly = true)
    public List<DepartmentDto> listDepartments() {
        UUID orgId = TenantContext.require();
        return departmentRepository.findByOrganizationIdOrderByName(orgId).stream()
                .map(DepartmentDto::from)
                .toList();
    }

    @Transactional
    public DepartmentDto createDepartment(String name) {
        UUID orgId = TenantContext.require();
        if (departmentRepository.existsByOrganizationIdAndNameIgnoreCase(orgId, name)) {
            throw new ConflictException("A department with this name already exists");
        }
        Department department = new Department();
        department.setOrganizationId(orgId); // from tenant context, never from the client
        department.setName(name);
        return DepartmentDto.from(departmentRepository.save(department));
    }
}
