package com.animechat.config;

import com.animechat.entity.Role;
import com.animechat.entity.User;
import com.animechat.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first admin from environment variables. Never overwrites an existing account. */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String username;
    private final String email;
    private final String password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                       @Value("${app.admin.username}") String username,
                       @Value("${app.admin.email}") String email,
                       @Value("${app.admin.password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.username = username;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            log.warn("ADMIN_EMAIL / ADMIN_PASSWORD not set: no admin account will be created.");
            return;
        }
        if (password.length() < 12) {
            log.warn("ADMIN_PASSWORD must be at least 12 characters: admin account not created.");
            return;
        }
        String normalized = email.trim().toLowerCase();
        if (users.existsByEmail(normalized) || users.existsByUsername(username)) {
            log.info("Admin account already exists, skipping seed.");
            return;
        }
        users.save(new User(username, normalized, encoder.encode(password), Role.ADMIN));
        log.info("Admin account created for {}", normalized);
    }
}