package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDeletionAnalysisDto {

    private Long userId;
    private String userName;

    private long activePlans;
    private long pendingInstallments;
    private long upcomingPayouts;
    private List<String> warnings;

    private boolean safeToDelete;
}
