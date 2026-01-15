package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class PlanDeletionAnalysisDto {

    private Long planId;
    private long activeMemberships;
    private long pendingInstallments;
    private long auctions;
    private long payouts;
    private boolean safeToHardDelete;
    private List<String> warnings;
}
