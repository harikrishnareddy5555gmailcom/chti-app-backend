package com.example.chitapp.service;

import com.example.chitapp.dto.PlanDeletionAnalysisDto;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanDeletionAnalysisService {

    private final ChitPlanRepository chitPlanRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final ChitAuctionRepository auctionRepository;
    private final PayoutRepository payoutRepository;

    public PlanDeletionAnalysisDto analyze(Long planId) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        long activeMemberships =
                membershipRepository.countByChitPlanIdAndStatus(planId, "ACTIVE");

        long pendingInstallments =
                installmentRepository.countByMembership_ChitPlan_IdAndPaymentStatusNot(
                        planId, "PAID"
                );

        long auctions =
                auctionRepository.countByChitPlanId(planId);

        long payouts =
                payoutRepository.countByChitPlan_Id(planId);

        List<String> warnings = new ArrayList<>();

        if (activeMemberships > 0)
            warnings.add(activeMemberships + " active memberships");

        if (pendingInstallments > 0)
            warnings.add(pendingInstallments + " pending installments");

        if (auctions > 0)
            warnings.add(auctions + " auctions exist");

        if (payouts > 0)
            warnings.add(payouts + " payouts exist");

        /*
         * 🔑 HARD DELETE RULE
         * - ONLY allowed if plan is already soft-deleted
         * - Data presence shows warnings, not blockers
         */
        boolean safeToHardDelete = Boolean.TRUE.equals(plan.getDeleted());

        return new PlanDeletionAnalysisDto(
                planId,
                activeMemberships,
                pendingInstallments,
                auctions,
                payouts,
                safeToHardDelete,
                warnings
        );
    }
}
