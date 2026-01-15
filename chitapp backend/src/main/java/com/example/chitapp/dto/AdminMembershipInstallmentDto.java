package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO used for Admin Membership Installment History API
 * Endpoint:
 * GET /api/admin/memberships/{membershipId}/installments
 */
@Data                   // Generates getters, setters, toString, equals, hashCode
@NoArgsConstructor      // Required by Jackson for deserialization
@AllArgsConstructor     // Used by controller mapping
public class AdminMembershipInstallmentDto {

    private Long id;
    private Integer monthNo;
    private LocalDate dueDate;
    private Double amountDue;
    private Double amountPaid;
    private String paymentStatus;
    private String transactionId;
    private String adminNotes;
    private String requestNotes;
    private LocalDateTime requestedAt;
    private LocalDate paidDate;
}
