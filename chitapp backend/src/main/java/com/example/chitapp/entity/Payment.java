package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;


    private String userEmail; // To link the payment to the member
    private String planName;
    private String month;     // e.g., "Month 1"
    private Double amount;
    private String status;    // e.g., "SUCCESS"
    private LocalDateTime paymentDate;
}