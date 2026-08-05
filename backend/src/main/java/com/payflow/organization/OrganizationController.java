package com.payflow.organization;

import com.payflow.auth.AuthPrincipal;
import com.payflow.auth.AuthService;
import com.payflow.auth.dto.AuthDtos.TokenResponse;
import com.payflow.organization.dto.OrganizationDtos.CreateDepartmentRequest;
import com.payflow.organization.dto.OrganizationDtos.DepartmentDto;
import com.payflow.organization.dto.OrganizationDtos.OrganizationDto;
import com.payflow.organization.dto.OrganizationDtos.SwitchOrganizationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("${app.api.base-path}/organizations")
@Tag(name = "Organizations")
@SecurityRequirement(name = "bearer-jwt")
public class OrganizationController {

    private final OrganizationService organizationService;
    private final AuthService authService;

    public OrganizationController(OrganizationService organizationService, AuthService authService) {
        this.organizationService = organizationService;
        this.authService = authService;
    }

    @GetMapping("/current")
    @Operation(summary = "Active organization profile")
    public OrganizationDto current() {
        return organizationService.current();
    }

    @PostMapping("/switch")
    @Operation(summary = "Switch active organization (must be a member); returns new tokens")
    public TokenResponse switchOrganization(@AuthenticationPrincipal AuthPrincipal principal,
                                            @Valid @RequestBody SwitchOrganizationRequest request) {
        return authService.switchOrganization(principal.id(), UUID.fromString(request.organizationId()));
    }

    @GetMapping("/departments")
    @Operation(summary = "List departments in the active organization")
    @PreAuthorize("hasAuthority('ORG_VIEW')")
    public List<DepartmentDto> departments() {
        return organizationService.listDepartments();
    }

    @PostMapping("/departments")
    @Operation(summary = "Create a department in the active organization")
    @PreAuthorize("hasAuthority('ORG_UPDATE')")
    public DepartmentDto createDepartment(@Valid @RequestBody CreateDepartmentRequest request) {
        return organizationService.createDepartment(request.name());
    }
}
