package com.example.chitapp.controller;

import com.example.chitapp.dto.MemberDashboardDto;
import com.example.chitapp.dto.PlanSummaryDto;
import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/member")
public class MemberDashboardController {

    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final BidRepository bidRepository;

    public MemberDashboardController(UserRepository userRepository,
                                     ChitMembershipRepository membershipRepository,
                                     InstallmentRepository installmentRepository,
                                     BidRepository bidRepository) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.installmentRepository = installmentRepository;
        this.bidRepository = bidRepository;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<MemberDashboardDto> getDashboard(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();

        List<ChitMembership> memberships =
                membershipRepository.findByUserIdAndStatus(user.getId(), "ACTIVE");


        List<PlanSummaryDto> summaries = memberships.stream().map(m -> {
            PlanSummaryDto dto = new PlanSummaryDto();
            ChitPlan plan = m.getChitPlan();

            // ✅ Updated line: now ordered by month number
            List<Installment> installments = installmentRepository.findByMembershipIdOrderByMonthNoAsc(m.getId());

            long paidCount = installments.stream()
                    .filter(i -> "PAID".equals(i.getPaymentStatus()))
                    .count();

            double totalPaid = installments.stream()
                    .filter(i -> i.getAmountPaid() != null)
                    .mapToDouble(Installment::getAmountPaid)
                    .sum();

            boolean hasWonBid = bidRepository.findByMembershipId(m.getId()).stream()
                    .anyMatch(b -> Boolean.TRUE.equals(b.getIsWinner()));

            LocalDate endDate = plan.getStartDate().plusMonths(plan.getTotalMonths());

            dto.setPlanId(plan.getId());
            dto.setPlanName(plan.getName());
            dto.setTotalMonths(plan.getTotalMonths());
            dto.setPaidMonths((int) paidCount);
            dto.setRemainingMonths(plan.getTotalMonths() - (int) paidCount);
            dto.setTotalPaidAmount(totalPaid);
            dto.setStartDate(plan.getStartDate());
            dto.setEndDate(endDate);
            dto.setDaysRemaining(ChronoUnit.DAYS.between(LocalDate.now(), endDate));
            dto.setHasWonBid(hasWonBid);

            return dto;
        }).collect(Collectors.toList());

        MemberDashboardDto dashboard = new MemberDashboardDto();
        dashboard.setUserId(user.getId());
        dashboard.setFullName(user.getFullName());
        dashboard.setActivePlans(summaries.stream().filter(p -> p.getDaysRemaining() > 0).toList());
        dashboard.setCompletedPlans(summaries.stream().filter(p -> p.getDaysRemaining() <= 0).toList());

        return ResponseEntity.ok(dashboard);
    }
}
