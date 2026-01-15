package com.example.chitapp.controller;

import com.example.chitapp.dto.AdminPendingInstallmentDto;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.repository.InstallmentRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/installments")
public class AdminInstallmentController {

    private final InstallmentRepository installmentRepository;

    public AdminInstallmentController(InstallmentRepository installmentRepository) {
        this.installmentRepository = installmentRepository;
    }

    @GetMapping("/pending")
    public ResponseEntity<List<AdminPendingInstallmentDto>> getPendingInstallments() {

        List<Installment> list =
                installmentRepository.findAdminPendingActiveInstallments();

        List<AdminPendingInstallmentDto> dto = list.stream()
                .map(i -> {
                    double due = i.getAmountDue() != null ? i.getAmountDue() : 0.0;
                    double paid = i.getAmountPaid() != null ? i.getAmountPaid() : 0.0;
                    double remaining = Math.max(due - paid, 0.0);
                    String status = i.getPaymentStatus() != null ? i.getPaymentStatus() : "PENDING";

                    return new AdminPendingInstallmentDto(
                            i.getId(),
                            i.getMembership().getUser().getFullName(),
                            i.getMembership().getChitPlan().getName(),
                            i.getMonthNo() != null ? i.getMonthNo() : 0,
                            i.getDueDate(),
                            due,
                            i.getMembership().getId(),
                            paid,
                            remaining,
                            status,
                            i.getAdminNotes()
                    );
                })
                .toList();

        return ResponseEntity.ok(dto);
    }
}
