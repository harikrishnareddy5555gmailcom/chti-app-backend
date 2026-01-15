package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "chit_auctions")
@Data
public class ChitAuction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "chit_plan_id")
    private ChitPlan chitPlan;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user; // The person requesting/winning

    private Integer monthNo;
    private Double bidAmount;    // The 'Discount' offered
    private Double prizeAmount;  // Final amount they take home
    private LocalDateTime requestedAt;

    private String status; // "REQUESTED", "WON", "REJECTED"

    // Getters and Setters...
}