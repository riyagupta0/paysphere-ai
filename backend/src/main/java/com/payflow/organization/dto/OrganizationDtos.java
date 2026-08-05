package com.payflow.organization.dto;

import com.payflow.organization.domain.Department;
import com.payflow.organization.domain.Organization;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.UUID;

public final class OrganizationDtos {

    private OrganizationDtos() {}

    public record OrganizationDto(
            UUID id, String name, String legalName, String taxId,
            String status, String defaultCurrency, String locale, String timezone) {

        public static OrganizationDto from(Organization o) {
            return new OrganizationDto(o.getId(), o.getName(), o.getLegalName(), o.getTaxId(),
                    o.getStatus().name(), o.getDefaultCurrency(), o.getLocale(), o.getTimezone());
        }
    }

    public record DepartmentDto(UUID id, String name) {
        public static DepartmentDto from(Department d) {
            return new DepartmentDto(d.getId(), d.getName());
        }
    }

    public record CreateDepartmentRequest(@NotBlank @Size(max = 120) String name) {}

    /** Public org signup: creates the organization and its first admin user. */
    public record RegisterOrganizationRequest(
            @NotBlank @Size(max = 150) String organizationName,
            @NotBlank @Email String adminEmail,
            @NotBlank @Size(min = 8, max = 100) String adminPassword,
            @NotBlank String adminFirstName,
            @NotBlank String adminLastName) {}

    public record SwitchOrganizationRequest(@NotBlank String organizationId) {}
}
