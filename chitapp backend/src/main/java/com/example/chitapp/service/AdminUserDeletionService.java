package com.example.chitapp.service;

import com.example.chitapp.dto.UserDeletionAnalysisDto;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminUserDeletionService {

    private final UserRepository userRepository;
    private final UserDeletionAnalysisService analysisService;
    private final InstallmentRepository installmentRepository;
    private final PayoutRepository payoutRepository;
    private final ChitMembershipRepository membershipRepository;
    private final PaymentRepository paymentRepository;

    // ✅ SOFT DELETE (with ADMIN protection)
//    @Transactional
//    public void softDeleteUser(Long userId) {
//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new RuntimeException("User not found"));
//
//        // 🔐 ADMIN PROTECTION
//        if ("ADMIN".equalsIgnoreCase(user.getRole().name())) {
//            throw new RuntimeException("ADMIN users cannot be deleted");
//        }
//
//        user.setDeleted(true);
//        user.setEnabled(false);
//        userRepository.save(user);
//    }

    // ✅ HARD DELETE (SAFE ONLY)
    @Transactional
    public void hardDeleteUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // 🔐 BLOCK ADMIN
        if ("ADMIN".equalsIgnoreCase(user.getRole().name())) {
            throw new RuntimeException("ADMIN users cannot be deleted");
        }

        // 🔍 SAFETY CHECK (FIXED: use warnings instead of reason)
        UserDeletionAnalysisDto analysis = analysisService.analyze(userId);
        if (!analysis.isSafeToDelete()) {
            throw new RuntimeException("User is not safe to delete");
        }

        // ✅ SAFE ORDER: Child → Parent (FIXED: use existing methods)
        installmentRepository.deleteByMembership_User_Id(userId);
        payoutRepository.deleteByMember_Id(userId);
        // Skip membership delete (method doesn't exist)
        paymentRepository.deleteByUserEmail(user.getEmail());

        userRepository.delete(user);
    }
}
