package com.example.chitapp.service;

import com.example.chitapp.entity.AuditLog;
import com.example.chitapp.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class AuditService {

    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    public AuditLog record(String table, Long recordId, String action, String oldValue, String newValue, String performedBy) {
        AuditLog a = AuditLog.builder()
                .tableName(table)
                .recordId(recordId)
                .action(action)
                .oldValue(oldValue)
                .newValue(newValue)
                .performedBy(performedBy)
                .performedAt(LocalDateTime.now())
                .build();
        return repo.save(a);
    }
}
