package com.gridpulse.auth.config;

import com.gridpulse.auth.model.Role;
import com.gridpulse.auth.model.User;
import com.gridpulse.auth.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds demo accounts on first start: admin/admin123, john/john123, priya/priya123 */
@Component
public class DataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        if (users.count() > 0) return;
        users.save(new User("admin", "admin@gridpulse.com", encoder.encode("admin123"), Role.ADMIN));
        users.save(new User("john", "john@gridpulse.com", encoder.encode("john123"), Role.USER));
        users.save(new User("priya", "priya@gridpulse.com", encoder.encode("priya123"), Role.USER));
    }
}
