package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "bids")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Bid {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "chit_plan_id")
    private ChitPlan chitPlan;

    @ManyToOne
    @JoinColumn(name = "membership_id") // Clarifies who placed the bid
    private ChitMembership membership;

    // Optional for FIXED plans, required for AUCTION plans
    private Double bidAmount;

    // The specific month the member wants to lift the money
    private Integer monthNo;

    private LocalDateTime bidDate;  // ✅ Changed from LocalDate to LocalDateTime

    // PENDING, APPROVED, REJECTED
    @Builder.Default
    private String status = "PENDING";

    private Boolean isWinner;

    // The prize amount actually paid to the member (calculated from chart for FIXED)
    private Double prizeAmount;

    private LocalDate payoutDate;
}
