package com.mwus.config;

import com.mwus.entity.AccountStatus;
import com.mwus.entity.Role;
import com.mwus.entity.User;
import com.mwus.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first administrator at startup, using credentials supplied through environment variables
 * (MWUS_ADMIN_EMAIL / MWUS_ADMIN_PASSWORD). No admin password is ever hard-coded in the repository.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String adminEmail;
    private final String adminPassword;

    public DataInitializer(UserRepository users, PasswordEncoder encoder,
                           @Value("${mwus.admin.email:}") String adminEmail,
                           @Value("${mwus.admin.password:}") String adminPassword) {
        this.users = users;
        this.encoder = encoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isBlank() || adminPassword.isBlank()) {
            log.info("No MWUS_ADMIN_EMAIL / MWUS_ADMIN_PASSWORD set: skipping admin creation.");
            return;
        }
        if (adminPassword.length() < 8) {
            log.warn("MWUS_ADMIN_PASSWORD is shorter than 8 characters: admin not created.");
            return;
        }
        String email = adminEmail.trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            return;
        }
        User admin = new User();
        admin.setFullName("MWUS Administrator");
        admin.setEmail(email);
        admin.setPasswordHash(encoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        admin.setAccountStatus(AccountStatus.ACTIVE);
        admin.setAnonymousAlias("MWUS-Moderator");
        users.save(admin);
        log.info("Administrator account created for {}", email);
    }
}
