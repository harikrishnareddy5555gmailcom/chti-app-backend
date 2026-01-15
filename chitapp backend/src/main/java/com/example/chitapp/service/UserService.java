package com.example.chitapp.service;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    /**
     * SOFT DELETE USER
     * - User is not removed from DB
     * - Login is disabled
     * - All financial history remains intact
     */
    @Transactional
    public void softDeleteUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ COMPLETE: Set ALL 3 flags for maximum safety
        user.setDeleted(true);     // logical delete flag
        user.setActive(false);     // login block (CustomUserDetailsService)
        user.setEnabled(false);    // legacy Spring Security flag

        // ✅ NEW: Audit timestamp (optional but enterprise-grade)
        user.setDeletedAt(LocalDateTime.now());

        userRepository.save(user);
    }

    /**
     * RESTORE USER (NEW - safe reverse operation)
     */
    @Transactional
    public void restoreUser(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // ✅ COMPLETE: Reset ALL 3 flags + clear audit
        user.setDeleted(false);
        user.setActive(true);
        user.setEnabled(true);
        user.setDeletedAt(null);

        userRepository.save(user);
    }
}
