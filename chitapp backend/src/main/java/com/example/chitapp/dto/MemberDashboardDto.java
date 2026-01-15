package com.example.chitapp.dto;

import java.util.List;

public class MemberDashboardDto {

    private Long userId;
    private String fullName;
    private List<PlanSummaryDto> activePlans;
    private List<PlanSummaryDto> completedPlans;

    // getters & setters
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public List<PlanSummaryDto> getActivePlans() { return activePlans; }
    public void setActivePlans(List<PlanSummaryDto> activePlans) { this.activePlans = activePlans; }
    public List<PlanSummaryDto> getCompletedPlans() { return completedPlans; }
    public void setCompletedPlans(List<PlanSummaryDto> completedPlans) { this.completedPlans = completedPlans; }
}
