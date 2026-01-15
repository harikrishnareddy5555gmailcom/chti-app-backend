package com.example.chitapp.service;

import com.example.chitapp.dto.PlanExportDto;
import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.example.chitapp.repository.BidRepository;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanExportService {

    private final ChitPlanRepository planRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final BidRepository bidRepository;

    public PlanExportDto collectPlanData(Long planId) {

        ChitPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        PlanExportDto dto = new PlanExportDto();
        dto.setPlanName(plan.getName());
        dto.setPlanType(plan.getPlanType());
        dto.setStatus(plan.getStatus());
        dto.setDeleted(Boolean.TRUE.equals(plan.getDeleted()));

        // MEMBERS
        dto.setMembers(
                membershipRepository.findByChitPlanId(planId).stream()
                        .map(m -> new PlanExportDto.MemberRow(
                                m.getUser().getFullName(),
                                m.getUser().getPhone(),
                                m.getStatus(),
                                Boolean.TRUE.equals(m.getHasLifted()),
                                m.getLiftedMonth()
                        )).toList()
        );

        // INSTALLMENTS
        dto.setInstallments(
                installmentRepository.findByMembership_ChitPlan_Id(planId).stream()
                        .map(i -> new PlanExportDto.InstallmentRow(
                                i.getMembership().getUser().getFullName(),
                                i.getMonthNo(),
                                i.getAmountDue(),
                                i.getAmountPaid() == null ? 0 : i.getAmountPaid(),
                                i.getPaymentStatus(),
                                i.getAdminNotes()
                        )).toList()
        );

        // BIDS / LIFTS
        dto.setBids(
                bidRepository.findByChitPlanId(planId).stream()
                        .map(b -> new PlanExportDto.BidRow(
                                b.getMembership().getUser().getFullName(),
                                b.getMonthNo(),
                                b.getPrizeAmount(),
                                b.getStatus()
                        )).toList()
        );

        return dto;
    }
}
