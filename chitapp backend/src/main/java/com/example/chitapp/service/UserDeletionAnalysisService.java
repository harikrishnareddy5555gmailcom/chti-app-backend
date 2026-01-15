package com.example.chitapp.service;

import com.example.chitapp.dto.UserDeletionAnalysisDto;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.Arrays;
import java.time.LocalDate;
import java.util.*;  // ✅ ADD THIS IMPORT

@Service
@RequiredArgsConstructor
public class UserDeletionAnalysisService {

    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final PayoutRepository payoutRepository;

    public UserDeletionAnalysisDto analyze(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if ("ADMIN".equalsIgnoreCase(user.getRole().name())) {
            return new UserDeletionAnalysisDto(
                    userId,
                    user.getFullName(),
                    0L, 0L, 0L,
                    Arrays.asList("ADMIN users cannot be deleted"),
                    false
            );
        }


        long activePlans =
                membershipRepository.countByUser_IdAndStatus(userId, "ACTIVE"); // ✅ CORRECT


        long pendingInstallments =
                installmentRepository.countPendingForActiveMemberships(userId);


        long upcomingPayouts =
                payoutRepository.countByMember_IdAndPayoutDateAfter(userId, LocalDate.now());

        boolean safeToDelete =
                activePlans == 0 &&
                        pendingInstallments == 0 &&
                        upcomingPayouts == 0;

        // ✅ FIXED: Added warnings list (line 39)
        List<String> warnings = new ArrayList<>();
        if (activePlans > 0) warnings.add(activePlans + " active plans");
        if (pendingInstallments > 0) warnings.add(pendingInstallments + " pending installments");
        if (upcomingPayouts > 0) warnings.add(upcomingPayouts + " upcoming payouts");

        return new UserDeletionAnalysisDto(
                userId,
                user.getFullName(),
                activePlans,
                pendingInstallments,
                upcomingPayouts,
                warnings,  // ✅ NEW PARAMETER
                safeToDelete
        );
    }
}
