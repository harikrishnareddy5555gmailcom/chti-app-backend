package com.example.chitapp.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "installments")
@Getter // Explicitly add these instead of just @Data
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Installment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link to member’s chit participation
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "membership_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private ChitMembership membership;

    // 1..N within the plan
    private Integer monthNo;

    // Schedule
    private LocalDate dueDate;

    // Financials
    // This will be 10,000 or 12,000 based on membership logic for that month
    private Double amountDue;
    private Double amountPaid;
    private Double lateFee;

    // Dividend earned in that particular month (for future logic/reporting)
    @Builder.Default
    private Double dividendEarned = 0.0;

    // Payment info
    private LocalDate paidDate;              // actual date of payment
    private LocalDateTime requestedAt;       // when member clicked "Request Payment"

    // PENDING, REQUESTED, PAID, LATE, REJECTED (as per your enum/string usage)
    @Column(nullable = false)
    @Builder.Default
    private String paymentStatus = "PENDING";

    private LocalDate paidAt;

    // Member’s note while requesting payment (optional)
    private String requestNotes;

    // ✅ NEW: Admin note while accepting payment/partial payment
    @Column(length = 500)
    private String adminNotes;

    // Transaction reference (UPI ID / bank ref / etc.)
    private String transactionId;

    // Optional free‑text note for transaction
    private String transactionNote;

    @Column(name = "is_winner")
    private Boolean isWinner = false;
    @Column(length = 20)
    private String status;
// PENDING, PARTIAL, PAID, CANCELLED




    // If NOT using @Data or @Getter, add this:
    public Boolean getIsWinner() {
        return isWinner;
    }

    public void setIsWinner(Boolean isWinner) {
        this.isWinner = isWinner;
    }
}
