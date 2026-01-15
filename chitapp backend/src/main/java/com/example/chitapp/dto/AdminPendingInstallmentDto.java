package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class AdminPendingInstallmentDto {

    private Long installmentId;
    private String memberName;
    private String chitPlanName;
    private int monthNo;
    private LocalDate dueDate;
    private double amountDue;
    private Long membershipId;

    // ✅ NEW: Needed for Partial Payments + better UI
    private double amountPaid;
    private double remainingAmount;
    private String paymentStatus;
    private String adminNotes;
}
