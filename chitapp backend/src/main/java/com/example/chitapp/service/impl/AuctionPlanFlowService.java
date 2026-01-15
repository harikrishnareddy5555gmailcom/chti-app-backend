package com.example.chitapp.service.impl;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.service.PlanFlowService;
import org.springframework.stereotype.Service;

@Service
public class AuctionPlanFlowService implements PlanFlowService {

    private final InstallmentRepository installmentRepository;

    public AuctionPlanFlowService(InstallmentRepository installmentRepository) {
        this.installmentRepository = installmentRepository;
    }

    @Override
    public void generateInstallments(ChitMembership membership) {
        // For now reuse fixed logic (we will customize later)
    }

    @Override
    public void handlePayment(Installment installment, double amountPaid) {
        installment.setAmountPaid(amountPaid);
        installment.setPaymentStatus("PAID");
        installmentRepository.save(installment);
    }

    @Override
    public void handleWinnerOrLift(ChitMembership membership, int monthNo) {
        // Bidding logic will move here later
    }

    @Override
    public double calculateInstallmentAmount(ChitMembership membership, int monthNo) {
        return membership.getChitPlan().getBaseInstallment();
    }

    @Override
    public String getPlanType() {
        return "AUCTION";
    }
}
