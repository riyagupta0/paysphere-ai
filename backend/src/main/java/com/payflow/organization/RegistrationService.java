package com.payflow.organization;

import com.payflow.auth.AuthService;
import com.payflow.auth.dto.AuthDtos.TokenResponse;
import com.payflow.common.error.ConflictException;
import com.payflow.common.error.ResourceNotFoundException;
import com.payflow.iam.domain.Role;
import com.payflow.iam.domain.User;
import com.payflow.iam.domain.UserStatus;
import com.payflow.iam.repository.RoleRepository;
import com.payflow.iam.repository.UserRepository;
import com.payflow.organization.domain.MembershipStatus;
import com.payflow.organization.domain.Organization;
import com.payflow.organization.domain.OrganizationMember;
import com.payflow.organization.dto.OrganizationDtos.RegisterOrganizationRequest;
import com.payflow.organization.repository.OrganizationMemberRepository;
import com.payflow.organization.repository.OrganizationRepository;
import java.util.Set;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Public onboarding: creates a new organization and its first Organization-Admin user,
 * links them via a membership, and returns an authenticated session for that tenant.
 */
@Service
public class RegistrationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationMemberRepository memberRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public RegistrationService(OrganizationRepository organizationRepository,
                               OrganizationMemberRepository memberRepository,
                               UserRepository userRepository, RoleRepository roleRepository,
                               PasswordEncoder passwordEncoder, AuthService authService) {
        this.organizationRepository = organizationRepository;
        this.memberRepository = memberRepository;
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    @Transactional
    public TokenResponse register(RegisterOrganizationRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.adminEmail())) {
            throw new ConflictException("A user with this email already exists");
        }
        Role adminRole = roleRepository.findByCode("ORG_ADMIN")
                .orElseThrow(() -> ResourceNotFoundException.of("Role", "ORG_ADMIN"));

        Organization org = new Organization();
        org.setName(request.organizationName());
        org.setLegalName(request.organizationName());
        organizationRepository.save(org);

        User admin = new User();
        admin.setEmail(request.adminEmail());
        admin.setPasswordHash(passwordEncoder.encode(request.adminPassword()));
        admin.setFirstName(request.adminFirstName());
        admin.setLastName(request.adminLastName());
        admin.setStatus(UserStatus.ACTIVE);
        admin.setRoles(Set.of(adminRole));
        userRepository.save(admin);

        OrganizationMember member = new OrganizationMember();
        member.setOrganizationId(org.getId());
        member.setUser(admin);
        member.setStatus(MembershipStatus.ACTIVE);
        memberRepository.save(member);

        return authService.issueTokensFor(admin, org.getId());
    }
}
