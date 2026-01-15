package com.example.chitapp.repository;

import com.example.chitapp.entity.NotificationConfig;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationConfigRepository extends JpaRepository<NotificationConfig, Long> {
    void deleteByChitPlanId(Long planId);


}
