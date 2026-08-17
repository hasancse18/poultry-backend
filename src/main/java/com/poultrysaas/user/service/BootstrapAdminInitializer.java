package com.poultrysaas.user.service;

import com.poultrysaas.common.config.BootstrapAdminProperties;
import com.poultrysaas.common.entity.Status;
import com.poultrysaas.user.entity.Role;
import com.poultrysaas.user.entity.User;
import com.poultrysaas.user.repository.RoleRepository;
import com.poultrysaas.user.repository.UserRepository;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Seeds the bootstrap SUPER_ADMIN on startup if it does not exist. Credentials
 * come from BOOTSTRAP_ADMIN_USERNAME / BOOTSTRAP_ADMIN_PASSWORD (dev defaults
 * only) so no secret is hardcoded or stored in a migration.
 */
@Slf4j
@Component
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final BootstrapAdminProperties properties;

    public BootstrapAdminInitializer(UserRepository userRepository, RoleRepository roleRepository,
                                     PasswordEncoder passwordEncoder, BootstrapAdminProperties properties) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String username = properties.bootstrapAdminUsername();
        if (userRepository.existsByUsername(username)) {
            return;
        }
        Role superAdmin = roleRepository.findByName("SUPER_ADMIN")
                .orElseThrow(() -> new IllegalStateException("SUPER_ADMIN role is not seeded"));
        User admin = new User();
        admin.setUsername(username);
        admin.setPasswordHash(passwordEncoder.encode(properties.bootstrapAdminPassword()));
        admin.setFullName("System Administrator");
        admin.setStatus(Status.ACTIVE);
        admin.setRoles(Set.of(superAdmin));
        userRepository.save(admin);
        log.warn("Bootstrap SUPER_ADMIN user '{}' created. Change the default password immediately.", username);
    }
}
