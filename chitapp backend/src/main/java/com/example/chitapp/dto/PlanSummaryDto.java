package com.example.chitapp.dto;

import java.time.LocalDate;

public class PlanSummaryDto {

    private Long planId;
    private String planName;
    private Integer totalMonths;
    private Integer paidMonths;
    private Integer remainingMonths;
    private Double totalPaidAmount;
    private LocalDate startDate;
    private LocalDate endDate;
    private Long daysRemaining;
    private Boolean hasWonBid;

    // getters & setters
    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public String getPlanName() { return planName; }
    public void setPlanName(String planName) { this.planName = planName; }
    public Integer getTotalMonths() { return totalMonths; }
    public void setTotalMonths(Integer totalMonths) { this.totalMonths = totalMonths; }
    public Integer getPaidMonths() { return paidMonths; }
    public void setPaidMonths(Integer paidMonths) { this.paidMonths = paidMonths; }
    public Integer getRemainingMonths() { return remainingMonths; }
    public void setRemainingMonths(Integer remainingMonths) { this.remainingMonths = remainingMonths; }
    public Double getTotalPaidAmount() { return totalPaidAmount; }
    public void setTotalPaidAmount(Double totalPaidAmount) { this.totalPaidAmount = totalPaidAmount; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public Long getDaysRemaining() { return daysRemaining; }
    public void setDaysRemaining(Long daysRemaining) { this.daysRemaining = daysRemaining; }
    public Boolean getHasWonBid() { return hasWonBid; }
    public void setHasWonBid(Boolean hasWonBid) { this.hasWonBid = hasWonBid; }
}
