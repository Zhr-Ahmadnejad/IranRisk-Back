package ir.riskstrategy.user;

import ir.riskstrategy.config.IranRiskProperties;
import ir.riskstrategy.role.Role;
import ir.riskstrategy.role.RoleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class InitialAdminProvisioner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialAdminProvisioner.class);

    private final IranRiskProperties properties;
    private final AdminUserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwordEncoder;

    public InitialAdminProvisioner(
            IranRiskProperties properties,
            AdminUserRepository users,
            RoleRepository roles,
            PasswordEncoder passwordEncoder
    ) {
        this.properties = properties;
        this.users = users;
        this.roles = roles;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String username = properties.getAdmin().getInitialUsername() == null ? "" : properties.getAdmin().getInitialUsername().trim();
        String password = properties.getAdmin().getInitialPassword() == null ? "" : properties.getAdmin().getInitialPassword();
        if (username.isEmpty() && password.isEmpty()) {
            return;
        }
        if (username.isEmpty() || password.isEmpty()) {
            throw new IllegalStateException("INITIAL_ADMIN_USERNAME and INITIAL_ADMIN_PASSWORD must be set together");
        }
        if (password.length() < 8 || password.length() > 72) {
            throw new IllegalStateException("INITIAL_ADMIN_PASSWORD must be between 8 and 72 characters");
        }
        if (users.existsByUsername(username)) {
            log.info("Initial admin account already exists; startup provisioning left it unchanged");
            return;
        }
        Role role = roles.findByName(Role.SUPER_ADMIN).orElseGet(() -> roles.save(new Role(Role.SUPER_ADMIN)));
        AdminUser admin = new AdminUser(username, passwordEncoder.encode(password));
        admin.addRole(role);
        users.save(admin);
        log.info("Initial SUPER_ADMIN account provisioned");
    }
}
