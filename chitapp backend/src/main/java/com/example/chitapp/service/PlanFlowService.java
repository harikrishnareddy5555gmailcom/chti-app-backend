package com.example.chitapp.service;

import com.example.chitapp.entity.*;

public interface PlanFlowService {

    void generateInstallments(ChitMembership membership);

    void handlePayment(Installment installment, double amountPaid);

    void handleWinnerOrLift(ChitMembership membership, int monthNo);

    double calculateInstallmentAmount(ChitMembership membership, int monthNo);

    String getPlanType();   // "FIXED" or "AUCTION"
}
