package com.example.chitapp.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "chit_memberships")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChitMembership {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chit_plan_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private ChitPlan chitPlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    @JsonIgnoreProperties({"hibernateLazyInitializer", "handler"})
    private User user;

    private LocalDate joinDate;

    @Column(nullable = false)
    @Builder.Default
    private Boolean hasLifted = false;

    // ✅ NEW: Tracks which month the member lifted the prize
    private Integer liftedMonth;

    private Double currentMonthlyInstallment;

    @Column(name = "status")
    @Builder.Default
    private String status = "ACTIVE";

    // ================= ADMIN PRIVATE NOTE (per member in this plan) =================

    @Column(columnDefinition = "TEXT")
    private String adminHistoryNote; // ✅ very long + multi-line text [web:666]

    private LocalDateTime adminHistoryNoteUpdatedAt;
    private LocalDateTime removedAt;




}
