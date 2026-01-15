package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "payouts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payout {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private ChitPlan chitPlan;

    @ManyToOne
    private User member;

    private Double amount;

    private String reason; // BID_WIN, MANUAL_DISTRIBUTION

    private LocalDate payoutDate;

    private String remarks;
}
