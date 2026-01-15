package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class DashboardStats {
    private long totalPlans;
    private long activePlans;
    private long totalMembers;
    private double totalCollected;
}