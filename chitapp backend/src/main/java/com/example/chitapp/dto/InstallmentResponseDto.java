package com.example.chitapp.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class InstallmentResponseDto {

    private Long id;
    private int monthNo;
    private LocalDate dueDate;
    private double amountDue;
    private double amountPaid;
    private String paymentStatus;
    private LocalDate paidAt;
    private String transactionId;
    private Long membershipId;
    private String chitPlanName;

    // ✅ NEW FIELDS ADDED
    private String memberName;
    private String notes;
    private LocalDateTime requestedAt;

    // ✅ NEW: Admin-side note visible to member
    private String adminNotes;

    // ✅ NEW: Remaining amount for PARTIAL/PENDING
    private double remainingAmount;

    // --- NEW GETTERS & SETTERS ---
    public String getMemberName() { return memberName; }
    public void setMemberName(String memberName) { this.memberName = memberName; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getRequestedAt() { return requestedAt; }
    public void setRequestedAt(LocalDateTime requestedAt) { this.requestedAt = requestedAt; }

    public String getAdminNotes() { return adminNotes; }
    public void setAdminNotes(String adminNotes) { this.adminNotes = adminNotes; }

    public double getRemainingAmount() { return remainingAmount; }
    public void setRemainingAmount(double remainingAmount) { this.remainingAmount = remainingAmount; }

    // --- EXISTING GETTERS & SETTERS ---
    public Long getMembershipId() { return membershipId; }
    public void setMembershipId(Long membershipId) { this.membershipId = membershipId; }

    public String getChitPlanName() { return chitPlanName; }
    public void setChitPlanName(String chitPlanName) { this.chitPlanName = chitPlanName; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public int getMonthNo() { return monthNo; }
    public void setMonthNo(int monthNo) { this.monthNo = monthNo; }

    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    public double getAmountDue() { return amountDue; }
    public void setAmountDue(double amountDue) { this.amountDue = amountDue; }

    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public LocalDate getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDate paidAt) { this.paidAt = paidAt; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
}
