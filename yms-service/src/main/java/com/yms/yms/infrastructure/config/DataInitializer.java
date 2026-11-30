package com.yms.yms.infrastructure.config;

import com.yms.yms.domain.user.entity.Role;
import com.yms.yms.domain.user.entity.User;
import com.yms.yms.domain.user.repository.RoleRepository;
import com.yms.yms.domain.user.repository.UserRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

@Configuration
public class DataInitializer {

    /**
     * Creates the bootstrap admin only when an environment-provided password is present.
     * This prevents a default production credential from being materialized.
     */
    @Bean
    ApplicationRunner ensureAdminUser(
            UserRepository users,
            RoleRepository roles,
            PasswordEncoder encoder,
            Environment environment) {
        return args -> {
            if (users.findByUsername("admin").isPresent()) {
                return;
            }
            String bootstrapPassword = environment.getProperty("YMS_BOOTSTRAP_ADMIN_PASSWORD");
            if (bootstrapPassword == null || bootstrapPassword.isBlank()) {
                return;
            }
            Role adminRole = roles.findByCode("ADMIN").orElse(null);
            if (adminRole == null) {
                return;
            }
            User user = new User();
            user.setUsername("admin");
            user.setPasswordHash(encoder.encode(bootstrapPassword));
            user.setEnabled(true);
            user.setRoles(Set.of(adminRole));
            users.save(user);
        };
    }
}
