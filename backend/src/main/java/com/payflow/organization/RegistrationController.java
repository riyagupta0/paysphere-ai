package com.payflow.organization;

import com.payflow.auth.dto.AuthDtos.TokenResponse;
import com.payflow.organization.dto.OrganizationDtos.RegisterOrganizationRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Public organization onboarding endpoint. */
@RestController
@RequestMapping("${app.api.base-path}/auth")
@Tag(name = "Authentication")
public class RegistrationController {

    private final RegistrationService registrationService;

    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @PostMapping("/register")
    @Operation(summary = "Register a new organization and its admin user")
    public TokenResponse register(@Valid @RequestBody RegisterOrganizationRequest request) {
        return registrationService.register(request);
    }
}
