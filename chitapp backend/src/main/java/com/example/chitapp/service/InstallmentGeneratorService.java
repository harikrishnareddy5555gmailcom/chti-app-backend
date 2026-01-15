package com.example.chitapp.service;

import com.example.chitapp.entity.ChitMembership;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.ChitMembershipRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

@Service
public class InstallmentGeneratorService {

    private final InstallmentRepository installmentRepository;
    private final ChitMembershipRepository membershipRepository;

    public InstallmentGeneratorService(InstallmentRepository installmentRepository, ChitMembershipRepository membershipRepository) {
        this.installmentRepository = installmentRepository;
        this.membershipRepository = membershipRepository;
    }

    /**
     * Generate initial installments for a member.
     * Uses 'baseInstallment' from the ChitPlan entity.
     */
    @Transactional
    public List<Installment> generateInstallments(ChitMembership membership) {
        ChitPlan plan = membership.getChitPlan();
        List<Installment> installmentList = new ArrayList<>();

        LocalDate startDate = plan.getStartDate() != null ? plan.getStartDate() : LocalDate.now();
        int totalMonths = (plan.getTotalMonths() != null && plan.getTotalMonths() > 0) ? plan.getTotalMonths() : 12;
        int dueDay = (plan.getDueDay() != null && plan.getDueDay() > 0) ? plan.getDueDay() : 15;

        double installmentAmount = plan.getBaseInstallment() != null ? plan.getBaseInstallment() : 0.0;

        int startMonthMaxDay = YearMonth.from(startDate).lengthOfMonth();
        LocalDate firstDueDate = startDate.withDayOfMonth(Math.min(dueDay, startMonthMaxDay));

        if (firstDueDate.isBefore(startDate)) {
            YearMonth nextMonth = YearMonth.from(startDate.plusMonths(1));
            firstDueDate = startDate.plusMonths(1).withDayOfMonth(Math.min(dueDay, nextMonth.lengthOfMonth()));
        }

        for (int i = 0; i < totalMonths; i++) {
            LocalDate dueDate = firstDueDate.plusMonths(i);
            YearMonth ym = YearMonth.from(dueDate);
            dueDate = dueDate.withDayOfMonth(Math.min(dueDay, ym.lengthOfMonth()));

            Installment installment = Installment.builder()
                    .membership(membership)
                    .monthNo(i + 1)
                    .dueDate(dueDate)
                    .amountDue(installmentAmount)
                    .amountPaid(0.0)
                    .paymentStatus("PENDING")
                    .build();

            installmentList.add(installment);
        }

        // Minor Change: Using saveAll for better performance (one DB hit instead of many)
        return installmentRepository.saveAll(installmentList);
    }

    /**
     * Member Lift Logic:
     * When a member wins (lifts), all future installments are updated
     * to the 'postLiftInstallment' from the ChitPlan entity.
     */
    @Transactional
    public void updateInstallmentsAfterLift(Long membershipId, Integer winMonthNo) {
        ChitMembership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new RuntimeException("Membership not found"));

        ChitPlan plan = membership.getChitPlan();

        // 1. Mark member as having lifted
        membership.setHasLifted(true);
        membershipRepository.save(membership);

        // 2. Find future installments (Months greater than the winning month)
        List<Installment> futureInstallments = installmentRepository
                .findByMembershipIdAndMonthNoGreaterThan(membershipId, winMonthNo);

        // 3. Update those future installments to the post-lift amount
        for (Installment inst : futureInstallments) {
            if (!"PAID".equals(inst.getPaymentStatus())) {
                // Minor Change: Added null-safety fallback to base installment if post-lift is missing
                double newAmount = (plan.getPostLiftInstallment() != null)
                        ? plan.getPostLiftInstallment()
                        : plan.getBaseInstallment();

                inst.setAmountDue(newAmount);
            }
        }

        // Minor Change: Using saveAll to update everything at once efficiently
        installmentRepository.saveAll(futureInstallments);
    }
}