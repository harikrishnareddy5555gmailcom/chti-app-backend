package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder  // ← Keep @Builder
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fullName;
    @Column(unique = true)
    private String email;
    private String phone;
    @Column(name = "password_hash")
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;
    private String profileImageUrl;
    private String resetToken;
    private LocalDateTime resetTokenExpiry;

    // ✅ FIXED: Remove @Builder.Default - Java field defaults work perfectly
    @Column(nullable = false)
    private Boolean deleted = false;

    @Column(nullable = false)
    private Boolean enabled = true;  // ← Removed @Builder.Default

    private LocalDateTime deletedAt;

    @Column(nullable = false)
    private Boolean active = true;   // ← Moved up + removed @Builder.Default

    public enum Role {
        MEMBER, ADMIN
    }
}
