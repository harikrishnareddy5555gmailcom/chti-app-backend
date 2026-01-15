package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "audit_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String tableName;
    private Long recordId;
    private String action; // CREATE, UPDATE, DELETE
    @Column(columnDefinition = "text")
    private String oldValue;
    @Column(columnDefinition = "text")
    private String newValue;
    private String performedBy;
    private LocalDateTime performedAt;
    @Column(name = "plan_id")
    private Long planId;

}
