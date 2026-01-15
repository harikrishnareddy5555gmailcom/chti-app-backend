package com.example.chitapp.dto;

import lombok.Data;

@Data
public class DashboardStatsDTO {

    // ---------------- ✅ PLANS ----------------
    private long totalPlans;
    private long activePlans;      // RUNNING / ACTIVE
    private long upcomingPlans;    // UPCOMING
    private long completedPlans;   // COMPLETED / CLOSED
    private long deletedPlans;     // deleted=true

    // ---------------- ✅ MEMBERS ----------------
    private long totalMembers;     // MEMBER only (deleted=false)
    private long activeMembers;    // MEMBER + enabled=true + active=true + deleted=false
    private long deletedMembers;   // MEMBER only (deleted=true)

    // ---------------- ✅ AMOUNT ----------------
    private double totalCollectedAmount; // sum(PAID)
    private double totalPendingAmount;   // sum(PENDING)

    // ---------------- ✅ INSTALLMENTS ----------------
    private long pendingInstallmentsCount; // PENDING + REQUESTED + PARTIAL
    private long overdueInstallmentsCount; // PENDING with dueDate < today
}
