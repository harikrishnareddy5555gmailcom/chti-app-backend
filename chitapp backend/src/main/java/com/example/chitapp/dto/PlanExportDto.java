package com.example.chitapp.dto;

import lombok.Data;
import java.util.List;

@Data
public class PlanExportDto {

    private String planName;
    private String planType;
    private String status;
    private boolean deleted;

    private List<MemberRow> members;
    private List<InstallmentRow> installments;
    private List<BidRow> bids;

    public record MemberRow(
            String name,
            String phone,
            String status,
            boolean hasLifted,
            Integer liftedMonth
    ) {}

    public record InstallmentRow(
            String memberName,
            int monthNo,
            double amountDue,
            double amountPaid,
            String status,
            String adminNotes
    ) {}

    public record BidRow(
            String memberName,
            int monthNo,
            double prizeAmount,
            String status
    ) {}
}
