package com.example.chitapp.config;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import static com.example.chitapp.entity.User.Role.ADMIN;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initDatabase(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepository.findByEmail("ha9502008950@gmail.com").isEmpty()) {
                User admin = User.builder()
                        .fullName("Hari Krishna Reddy")
                        .email("ha9502008950@gmail.com")
                        .passwordHash(passwordEncoder.encode("admin123"))
                        .role(ADMIN)
                        // ✅ FIXED: Explicit boolean defaults
                        .active(true)
                        .deleted(false)
                        .enabled(true)
                        .build();
                userRepository.save(admin);
                System.out.println("✅ Manual Admin created: ha9502008950@gmail.com /admin123");
                System.out.println("✅ Manual Admin created: ha9502008950@gmail.com /admin123");
            }
        };
    }
}
