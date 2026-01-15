package com.example.chitapp.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AdminUserListDto {

    private Long id;
    private String fullName;
    private String email;
    private String phone;
    private String role;

    private String status; // ACTIVE / DISABLED / DELETED
}
