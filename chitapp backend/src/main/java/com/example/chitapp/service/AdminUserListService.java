package com.example.chitapp.service;

import com.example.chitapp.dto.AdminUserListDto;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.ChitMembershipRepository;
import com.example.chitapp.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminUserListService {

    private final UserRepository userRepository;
    private final ChitMembershipRepository chitMembershipRepository;  // ✅ NEW: For REMOVED status

    /**
     * 🔹 1️⃣ ACTIVE USERS ONLY (main dashboard)
     */
    public List<AdminUserListDto> getAllUsers() {
        return userRepository.findByDeletedFalse()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    /**
     * 🔹 2️⃣ ALL USERS (active + deleted - admin overview)
     */
    public List<AdminUserListDto> getAllUsersIncludingDeleted() {
        return userRepository.findAll()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    /**
     * 🔹 3️⃣ DELETED USERS ONLY (restore page)
     */
    public List<AdminUserListDto> getDeletedUsers() {
        return userRepository.findByDeletedTrue()
                .stream()
                .map(this::mapToDto)
                .toList();
    }

    /**
     * 🔹 4️⃣ SMART SEARCH (ALL users - active + deleted)
     */
    public List<AdminUserListDto> searchUsers(String keyword) {
        List<User> users = userRepository
                .findByDeletedFalseAndFullNameContainingIgnoreCase(keyword);

        if (users.isEmpty()) {
            users = userRepository
                    .findByDeletedFalseAndEmailContainingIgnoreCase(keyword);
        }

        return users.stream()
                .map(this::mapToDto)
                .toList();
    }

    /**
     * 🔹 5️⃣ ENTERPRISE STATUS LOGIC - With REMOVED status
     */
    private AdminUserListDto mapToDto(User user) {
        String status;

        if (Boolean.TRUE.equals(user.getDeleted())) {
            status = "DELETED";
        } else if (Boolean.FALSE.equals(user.getEnabled())) {
            status = "DISABLED";
        } else if ("ADMIN".equals(user.getRole().name())) {
            status = "ACTIVE";  // ✅ ADMINS ALWAYS ACTIVE
        } else {
            // Regular members: check chit plans
            boolean hasActivePlan = chitMembershipRepository
                    .existsByUserIdAndStatus(user.getId(), "ACTIVE");
            status = hasActivePlan ? "ACTIVE" : "REMOVED";
        }

        return new AdminUserListDto(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole().name(),
                status
        );
    }

}
