package com.example.issuetracker.config;

import com.example.issuetracker.model.Role;
import com.example.issuetracker.model.User;
import com.example.issuetracker.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Locale;

@Configuration
public class AdminSeeder {
    @Bean
    CommandLineRunner createInitialAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:}") String adminEmail,
            @Value("${app.admin.password:}") String adminPassword,
            @Value("${app.admin.name:System Administrator}") String adminName) {
        return args -> {
            if (adminEmail == null || adminEmail.isBlank() || adminPassword == null || adminPassword.isBlank()) {
                System.out.println("ADMIN_EMAIL/ADMIN_PASSWORD not set; skipping initial admin creation.");
                return;
            }
            String email = adminEmail.trim().toLowerCase(Locale.ROOT);
            if (!userRepository.existsByEmailIgnoreCase(email)) {
                User admin = new User(adminName, email, passwordEncoder.encode(adminPassword), Role.ADMIN);
                userRepository.save(admin);
                System.out.println("Initial ADMIN account created: " + email);
            } else {
                System.out.println("Admin account already exists: " + email);
            }
        };
    }
}
