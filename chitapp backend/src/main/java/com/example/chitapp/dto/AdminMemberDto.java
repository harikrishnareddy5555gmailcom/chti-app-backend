package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data                   // Generates getters, setters, toString, equals, hashCode
@NoArgsConstructor      // Required by Jackson for deserialization
@AllArgsConstructor
public class AdminMemberDto {

    private Long userId;
    private String name;
    private String mobile;
    private String planName;
    private Integer totalInstallments;
    private Integer completedInstallments;
    private String status;


}
