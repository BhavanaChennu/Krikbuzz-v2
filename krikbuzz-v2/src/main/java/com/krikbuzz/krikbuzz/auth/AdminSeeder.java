package com.krikbuzz.krikbuzz.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final String email, password;

    public AdminSeeder(UserRepository users, PasswordEncoder encoder,
                       @Value("${ADMIN_EMAIL:}") String email, @Value("${ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.email = email.toLowerCase();
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.length() < 8) return;
        // only the configured account is admin
        users.findAll().stream().filter(u -> "ADMIN".equals(u.role) && !u.email.equals(email))
                .forEach(u -> { u.role = "FAN"; users.save(u); });
        User u = users.findByEmail(email).orElseGet(User::new);
        u.email = email;
        u.name = "Admin";
        u.role = "ADMIN";
        u.passwordHash = encoder.encode(password);
        users.save(u);
    }
}
