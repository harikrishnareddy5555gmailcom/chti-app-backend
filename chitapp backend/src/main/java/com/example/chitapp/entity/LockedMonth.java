package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "locked_months")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LockedMonth {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long planId;
    private Integer monthNo;
    private boolean isLocked;
}