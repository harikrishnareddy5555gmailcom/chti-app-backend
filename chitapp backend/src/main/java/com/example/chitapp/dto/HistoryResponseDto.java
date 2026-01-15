package com.example.chitapp.dto;

import com.example.chitapp.entity.Bid;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
public class HistoryResponseDto {
    private List<Map<String, Object>> payments; // ✅ now supports adminNotes/requestNotes + minimal membership/plan
    private List<Bid> winnings;
    private Double totalPaid;
    private Double totalLifted;
}
