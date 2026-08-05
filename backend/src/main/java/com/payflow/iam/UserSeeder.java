package com.payflow.iam;

import com.payflow.common.seed.DataSeeder;
import com.payflow.iam.domain.Role;
import com.payflow.iam.domain.User;
import com.payflow.iam.domain.UserStatus;
import com.payflow.iam.repository.RoleRepository;
import com.payflow.iam.repository.UserRepository;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds one demo account per role (PRD 59). Development-only credentials.
 * Idempotent: skips users that already exist.
 */
@Component
public class UserSeeder implements DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(UserSeeder.class);

    /** Development-only password shared by all demo accounts. */
    public static final String DEMO_PASSWORD = "Password123!";

    private record DemoUser(String email, String firstName, String lastName, String roleCode) {}

    private static final List<DemoUser> DEMO_USERS = List.of(
            new DemoUser("admin@demo.com", "Aarav", "Admin", "PLATFORM_ADMIN"),
            new DemoUser("orgadmin@demo.com", "Isha", "Sharma", "ORG_ADMIN"),
            new DemoUser("procurement@demo.com", "Rohan", "Mehta", "PROCUREMENT_OFFICER"),
            new DemoUser("manager@demo.com", "Priya", "Nair", "APPROVER"),
            new DemoUser("employee@demo.com", "Karan", "Verma", "BUYER"),
            new DemoUser("vendor@demo.com", "Neha", "Gupta", "VENDOR_ADMIN"),
            new DemoUser("finance@demo.com", "Vikram", "Rao", "FINANCE_OFFICER"),
            new DemoUser("warehouse@demo.com", "Sanjay", "Patel", "WAREHOUSE_OFFICER"),
            new DemoUser("logistics@demo.com", "Meera", "Iyer", "LOGISTICS_OFFICER"),
            new DemoUser("auditor@demo.com", "Anita", "Desai", "AUDITOR"),
            // Admin of the second demo organization (used for tenant-isolation demos).
            new DemoUser("globex.admin@demo.com", "Vivaan", "Bhatt", "ORG_ADMIN"));

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    public UserSeeder(UserRepository userRepository, RoleRepository roleRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public int order() {
        return 10; // after roles/permissions (seeded by Flyway)
    }

    @Override
    public String name() {
        return "demo-users";
    }

    @Override
    @Transactional
    public void seed() {
        String hash = passwordEncoder.encode(DEMO_PASSWORD);
        int created = 0;
        for (DemoUser demo : DEMO_USERS) {
            if (userRepository.existsByEmailIgnoreCase(demo.email())) {
                continue;
            }
            Role role = roleRepository.findByCode(demo.roleCode()).orElse(null);
            if (role == null) {
                log.warn("Role {} not found; skipping demo user {}", demo.roleCode(), demo.email());
                continue;
            }
            User user = new User();
            user.setEmail(demo.email());
            user.setPasswordHash(hash);
            user.setFirstName(demo.firstName());
            user.setLastName(demo.lastName());
            user.setStatus(UserStatus.ACTIVE);
            user.setRoles(Set.of(role));
            userRepository.save(user);
            created++;
        }
        log.info("Demo users seeded ({} new, {} total defined).", created, DEMO_USERS.size());
    }
}
