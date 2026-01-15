package com.example.chitapp.controller;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin/users")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateUserRequest req) {
        if (userRepository.findByEmail(req.getEmail()).isPresent()) {
            return ResponseEntity.badRequest().body("Email already exists");
        }
        User u = User.builder()
                .fullName(req.getFullName())
                .email(req.getEmail())
                .phone(req.getPhone())
                .passwordHash(passwordEncoder.encode(req.getPassword()))
                .role(req.getRole() != null ? req.getRole() : User.Role.MEMBER)
                .active(true)      // ✅ FIXED
                .deleted(false)    // ✅ FIXED
                .enabled(true)     // ✅ FIXED
                .build();
        userRepository.save(u);
        return ResponseEntity.ok(u);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUser(@PathVariable Long id) {
        Optional<User> u = userRepository.findById(id);
        return u.map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    // Inside UserController.java

    /**
     * ✅ NEW: Get users who are 'MEMBER' and NOT already in this specific plan.
     * This is used for the "Assign Member" dropdown.
     */
    @GetMapping("/available-for-plan/{planId}")
    public ResponseEntity<List<User>> getAvailableMembers(@PathVariable Long planId) {
        // Calls the custom query we added to the UserRepository
        List<User> availableUsers = userRepository.findAvailableMembersForPlan(planId);

        // Log the count to your console for debugging
        System.out.println("DEBUG: Found " + availableUsers.size() + " members available for Plan ID: " + planId);

        return ResponseEntity.ok(availableUsers);
    }

    public static class CreateUserRequest {
        private String fullName;
        private String email;
        private String phone;
        private String password;
        private User.Role role;
        // getters & setters
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getPhone() { return phone; }
        public void setPhone(String phone) { this.phone = phone; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public User.Role getRole() { return role; }
        public void setRole(User.Role role) { this.role = role; }
    }
}
