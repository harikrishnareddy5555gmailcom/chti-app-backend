package com.example.chitapp.repository;

import com.example.chitapp.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByTableNameAndRecordId(String tableName, Long recordId);
    List<AuditLog> findByPerformedBy(String performedBy);
//    void deleteByEntityTypeAndEntityId(String entityType, Long entityId);

    void deleteByTableNameAndRecordId(String tableName, Long recordId);

    void deleteByPlanId(Long planId);
    void deleteByAction(String action);




}
