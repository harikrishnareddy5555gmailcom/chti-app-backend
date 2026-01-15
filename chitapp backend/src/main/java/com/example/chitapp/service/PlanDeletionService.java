package com.example.chitapp.service;

import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PlanDeletionService {

    private final ChitPlanRepository chitPlanRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final BidRepository bidRepository;
    private final ChitAuctionRepository auctionRepository;
    private final LockedMonthRepository lockedMonthRepository;
    private final PaymentRepository paymentRepository;
    private final PayoutRepository payoutRepository;
    private final AuditLogRepository auditLogRepository;
    private final NotificationConfigRepository notificationConfigRepository;

    /**
     * 🔥 HARD DELETE PLAN (FINAL AUTHORITY)
     *
     * RULES ENFORCED HERE — FRONTEND CANNOT BYPASS
     */
    @Transactional
    public void hardDeletePlan(Long planId) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        // 🔐 RULE 1: MUST BE SOFT DELETED
        if (!Boolean.TRUE.equals(plan.getDeleted())) {
            throw new RuntimeException("Plan must be soft deleted first");
        }

        // 🔐 RULE 2: ZIP MUST BE DOWNLOADED
        if (plan.getZipDownloadedAt() == null) {
            throw new RuntimeException(
                    "ZIP export must be downloaded before hard delete"
            );
        }

        // ===== SAFE DELETION ORDER =====
        installmentRepository.deleteByMembership_ChitPlan_Id(planId);
        paymentRepository.deleteByPlanName(plan.getName());
        bidRepository.deleteByChitPlanId(planId);
        auctionRepository.deleteByChitPlanId(planId);
        lockedMonthRepository.deleteByPlanId(planId);
        payoutRepository.deleteByChitPlan_Id(planId);
        membershipRepository.deleteByChitPlanId(planId);
        notificationConfigRepository.deleteByChitPlanId(planId);
        auditLogRepository.deleteByTableNameAndRecordId("CHIT_PLAN", planId);

        chitPlanRepository.delete(plan);
    }
}
