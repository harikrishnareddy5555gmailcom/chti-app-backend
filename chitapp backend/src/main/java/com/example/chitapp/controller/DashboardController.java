package com.example.chitapp.controller;

import com.example.chitapp.dto.DashboardStatsDTO;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.ChitPlanRepository;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class DashboardController {

    private final ChitPlanRepository planRepository;
    private final UserRepository userRepository;
    private final InstallmentRepository installmentRepository;

    public DashboardController(
            ChitPlanRepository planRepository,
            UserRepository userRepository,
            InstallmentRepository installmentRepository
    ) {
        this.planRepository = planRepository;
        this.userRepository = userRepository;
        this.installmentRepository = installmentRepository;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DashboardStatsDTO> getStats() {

        // ✅ DTO Response
        DashboardStatsDTO stats = new DashboardStatsDTO();

        // =========================================================
        // ✅ PLANS
        // =========================================================
        long totalPlans = planRepository.count();

        // active plans (RUNNING preferred, fallback ACTIVE)
        long activePlans = 0;
        try {
            activePlans = planRepository.countByStatus("RUNNING");
            if (activePlans == 0) {
                activePlans = planRepository.countByStatus("ACTIVE");
            }
        } catch (Exception ignored) {
        }

        // upcoming plans (DRAFT or UPCOMING)
        long upcomingPlans = 0;
        try {
            upcomingPlans = planRepository.countByStatus("DRAFT");
            if (upcomingPlans == 0) {
                upcomingPlans = planRepository.countByStatus("UPCOMING");
            }
        } catch (Exception ignored) {
        }

        // completed plans (COMPLETED or CLOSED)
        long completedPlans = 0;
        try {
            completedPlans = planRepository.countByStatus("COMPLETED");
            completedPlans += planRepository.countByStatus("CLOSED");
        } catch (Exception ignored) {
        }

        // deleted plans
        long deletedPlans = 0;
        try {
            deletedPlans = planRepository.findByDeletedTrue().size();
        } catch (Exception ignored) {
        }

        stats.setTotalPlans(totalPlans);
        stats.setActivePlans(activePlans);
        stats.setUpcomingPlans(upcomingPlans);
        stats.setCompletedPlans(completedPlans);
        stats.setDeletedPlans(deletedPlans);

        // =========================================================
        // ✅ MEMBERS
        // =========================================================
        long totalMembers = userRepository.countByRoleAndDeletedFalse(User.Role.MEMBER);

        long activeMembers = userRepository.countByRoleAndDeletedFalseAndEnabledTrueAndActiveTrue(User.Role.MEMBER);

        long deletedMembers = 0;
        try {
            deletedMembers = userRepository.findByRoleAndDeletedFalse(User.Role.MEMBER).size() - (int) totalMembers;
            // ❌ above is unsafe due to logic mismatch, so we do the proper way below
        } catch (Exception ignored) {
        }

        // ✅ Proper deleted member count
        try {
            deletedMembers = userRepository.findByDeletedTrue()
                    .stream()
                    .filter(u -> u.getRole() == User.Role.MEMBER)
                    .count();
        } catch (Exception ignored) {
        }

        stats.setTotalMembers(totalMembers);
        stats.setActiveMembers(activeMembers);
        stats.setDeletedMembers(deletedMembers);

        // =========================================================
        // ✅ AMOUNTS
        // =========================================================
        Double paidSum = installmentRepository.sumAllPaidInstallments();
        Double pendingSum = installmentRepository.sumAllPendingInstallments();

        stats.setTotalCollectedAmount(paidSum != null ? paidSum : 0.0);
        stats.setTotalPendingAmount(pendingSum != null ? pendingSum : 0.0);

        // =========================================================
        // ✅ INSTALLMENTS COUNTS
        // =========================================================
        long pendingInstallmentsCount =
                installmentRepository.countByPaymentStatus("PENDING")
                        + installmentRepository.countByPaymentStatus("REQUESTED")
                        + installmentRepository.countByPaymentStatus("PARTIAL");

        long overdueInstallmentsCount = installmentRepository.countOverdueInstallments();

        stats.setPendingInstallmentsCount(pendingInstallmentsCount);
        stats.setOverdueInstallmentsCount(overdueInstallmentsCount);

        return ResponseEntity.ok(stats);
    }
}
