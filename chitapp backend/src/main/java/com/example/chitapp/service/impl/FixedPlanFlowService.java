package com.example.chitapp.service.impl;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.service.PlanFlowService;
import com.example.chitapp.service.InstallmentGeneratorService;
import org.springframework.stereotype.Service;

@Service
public class FixedPlanFlowService implements PlanFlowService {

    private final InstallmentGeneratorService generator;
    private final InstallmentRepository installmentRepository;

    public FixedPlanFlowService(InstallmentGeneratorService generator,
                                InstallmentRepository installmentRepository) {
        this.generator = generator;
        this.installmentRepository = installmentRepository;
    }

    @Override
    public void generateInstallments(ChitMembership membership) {
        generator.generateInstallments(membership);
    }

    @Override
    public void handlePayment(Installment installment, double amountPaid) {
        installment.setAmountPaid(amountPaid);
        installment.setPaymentStatus("PAID");
        installmentRepository.save(installment);
    }

    @Override
    public void handleWinnerOrLift(ChitMembership membership, int monthNo) {
        generator.updateInstallmentsAfterLift(membership.getId(), monthNo);
    }

    @Override
    public double calculateInstallmentAmount(ChitMembership membership, int monthNo) {
        return membership.getChitPlan().getBaseInstallment();
    }

    @Override
    public String getPlanType() {
        return "FIXED";
    }
}
