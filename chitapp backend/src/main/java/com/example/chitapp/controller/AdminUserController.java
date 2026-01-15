package com.example.chitapp.controller;

import com.example.chitapp.dto.UserDeletionAnalysisDto;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import com.example.chitapp.service.AdminUserDeletionService;
import com.example.chitapp.service.AdminUserListService;
import com.example.chitapp.service.UserDeletionAnalysisService;
import com.example.chitapp.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/user-management")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserListService adminUserListService;
    private final UserRepository userRepository;
    private final UserService userService;
    private final AdminUserDeletionService adminUserDeletionService; // HARD delete only
    private final UserDeletionAnalysisService analysisService;

    /* ================= LIST ================= */

    @GetMapping("/list")
    public ResponseEntity<?> getAllUsers() {
        return ResponseEntity.ok(adminUserListService.getAllUsers());
    }

    @GetMapping("/all")
    public ResponseEntity<?> getAllUsersIncludingDeleted() {
        return ResponseEntity.ok(adminUserListService.getAllUsersIncludingDeleted());
    }

    @GetMapping("/deleted")
    public ResponseEntity<?> getDeletedUsers() {
        return ResponseEntity.ok(adminUserListService.getDeletedUsers());
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchUsers(@RequestParam String q) {
        return ResponseEntity.ok(adminUserListService.searchUsers(q));
    }

    /* ================= ✅ NEW: MEMBERS LIST FOR ANNOUNCEMENTS ================= */

    @GetMapping("/members")
    public ResponseEntity<?> getAllMembersOnly() {

        // ✅ get all users (active only) from list service
        // Here we filter only MEMBER role users.
        List<User> users = userRepository.findByDeletedFalse();

        List<Map<String, Object>> members = users.stream()
                .filter(u -> u.getRole() != null && u.getRole() == User.Role.MEMBER)
                .map(u -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("id", u.getId());
                    m.put("fullName", u.getFullName());
                    m.put("email", u.getEmail());
                    m.put("phone", u.getPhone());
                    m.put("enabled", u.getEnabled());
                    return m;
                })
                .collect(Collectors.toList());

        return ResponseEntity.ok(Map.of(
                "members", members,
                "count", members.size()
        ));
    }

    /* ================= ANALYSIS ================= */

    @GetMapping("/{userId}/delete-analysis")
    public ResponseEntity<UserDeletionAnalysisDto> getDeleteAnalysis(@PathVariable Long userId) {
        return ResponseEntity.ok(analysisService.analyze(userId));
    }

    /* ================= SOFT DELETE (FIXED) ================= */

    @PostMapping("/{userId}/soft-delete")
    public ResponseEntity<?> softDeleteUser(
            @PathVariable Long userId,
            Authentication authentication
    ) {
        String adminEmail = authentication.getName();
        User adminUser = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        if (userId.equals(adminUser.getId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cannot delete yourself"));
        }

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (targetUser.getRole() == User.Role.ADMIN) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cannot delete admin users"));
        }

        UserDeletionAnalysisDto analysis = analysisService.analyze(userId);
        if (!analysis.isSafeToDelete()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Cannot soft-delete user",
                    "warnings", analysis.getWarnings()
            ));
        }

        // ✅ SINGLE SOURCE OF TRUTH
        userService.softDeleteUser(userId);

        return ResponseEntity.ok(Map.of(
                "message", "User soft deleted successfully"
        ));
    }

    /* ================= BULK ================= */

    @PostMapping("/bulk-soft-delete")
    public ResponseEntity<?> bulkSoftDelete(@RequestBody List<Long> userIds) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String adminEmail = auth.getName();
        User adminUser = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        List<Long> safeIds = userIds.stream()
                .filter(id -> !id.equals(adminUser.getId()))
                .filter(id -> {
                    User user = userRepository.findById(id).orElse(null);
                    return user != null && user.getRole() != User.Role.ADMIN;
                })
                .toList();

        safeIds.forEach(userService::softDeleteUser);

        return ResponseEntity.ok(Map.of(
                "message", safeIds.size() + " users soft deleted successfully",
                "deletedCount", safeIds.size(),
                "totalRequested", userIds.size(),
                "blockedCount", userIds.size() - safeIds.size()
        ));
    }

    @PostMapping("/restore")
    public ResponseEntity<?> restoreUser(@RequestBody List<Long> userIds) {
        userIds.forEach(userService::restoreUser);
        return ResponseEntity.ok(Map.of(
                "message", userIds.size() + " users restored successfully"
        ));
    }

    @PostMapping("/bulk-restore")
    public ResponseEntity<?> bulkRestoreUsers(@RequestBody List<Long> userIds) {
        return restoreUser(userIds);
    }

    /* ================= HARD DELETE ================= */

    @DeleteMapping("/{userId}/hard-delete")
    public ResponseEntity<?> hardDeleteUser(
            @PathVariable Long userId,
            Authentication authentication
    ) {
        String adminEmail = authentication.getName();
        User adminUser = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        if (userId.equals(adminUser.getId())) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cannot delete yourself"));
        }

        User targetUser = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (targetUser.getRole() == User.Role.ADMIN) {
            return ResponseEntity.badRequest().body(Map.of("error", "Cannot delete admin users"));
        }

        UserDeletionAnalysisDto analysis = analysisService.analyze(userId);
        if (!analysis.isSafeToDelete()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Cannot hard-delete user",
                    "warnings", analysis.getWarnings()
            ));
        }

        adminUserDeletionService.hardDeleteUser(userId);
        return ResponseEntity.ok(Map.of("message", "User permanently deleted"));
    }
}
