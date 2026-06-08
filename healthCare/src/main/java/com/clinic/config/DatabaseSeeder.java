package com.clinic.config;

import com.clinic.model.User;
import com.clinic.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        // Automatically checks if an admin user profile already exists
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            
            // Pass plain text here! The system hashes it automatically.
            admin.setPassword(passwordEncoder.encode("admin123")); 
            
            admin.setFullName("System Root Administrator");
            admin.setEmail("admin@clinic.com");
            admin.setRole("ROLE_ADMIN");

            userRepository.save(admin);
            System.out.println(">> Database Initialization: Default Admin account provisioned with automatic BCrypt hashing.");
        }
    }
}