package com.example.chitapp.controller;

import com.example.chitapp.dto.InstallmentResponseDto;
import com.example.chitapp.dto.PaymentRequestDto;
import com.example.chitapp.entity.ChitMembership;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.ChitMembershipRepository;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.UserRepository;
import com.example.chitapp.service.*;
import com.example.chitapp.util.TransactionUtil;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api")
public class InstallmentController {

    private final InstallmentRepository installmentRepository;
    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;
    private final AuditService auditService;
    private final SmsService smsService;
    private final EmailService emailService;
    private final PdfService pdfService;
    private final NotificationService notificationService;

    public InstallmentController(
            InstallmentRepository installmentRepository,
            UserRepository userRepository,
            ChitMembershipRepository membershipRepository,
            AuditService auditService,
            SmsService smsService,
            EmailService emailService,
            PdfService pdfService,
            NotificationService notificationService) {

        this.installmentRepository = installmentRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.auditService = auditService;
        this.smsService = smsService;
        this.emailService = emailService;
        this.pdfService = pdfService;
        this.notificationService = notificationService;
    }

    // ========================= MEMBER =========================

    @GetMapping("/member/installments")
    public ResponseEntity<List<InstallmentResponseDto>> getMyInstallments(Authentication authentication) {
        String email = authentication.getName();
        User user = userRepository.findByEmail(email).orElseThrow(() -> new RuntimeException("User not found"));

        List<ChitMembership> memberships = membershipRepository.findAllByUserIdAndStatus(user.getId(), "ACTIVE");
        List<InstallmentResponseDto> response = new ArrayList<>();

        for (ChitMembership membership : memberships) {
            if (membership.getStatus() == null ||
                    !"ACTIVE".equalsIgnoreCase(membership.getStatus())) {
                continue;
            }
            List<Installment> installments =
                    installmentRepository.findByMembershipIdOrderByMonthNoAsc(membership.getId())
                            .stream()
                            .filter(i -> !"CANCELLED".equalsIgnoreCase(i.getPaymentStatus()))
                            .toList();

            for (Installment ins : installments) {

                double due = ins.getAmountDue() != null ? ins.getAmountDue() : 0.0;
                double paid = ins.getAmountPaid() != null ? ins.getAmountPaid() : 0.0;
                double remaining = Math.max(due - paid, 0.0);

                InstallmentResponseDto dto = new InstallmentResponseDto();
                dto.setId(ins.getId());
                dto.setMonthNo(ins.getMonthNo() != null ? ins.getMonthNo() : 0);
                dto.setDueDate(ins.getDueDate());
                dto.setAmountDue(due);
                dto.setAmountPaid(paid);
                dto.setRemainingAmount(remaining);
                dto.setPaymentStatus(ins.getPaymentStatus() != null ? ins.getPaymentStatus() : "PENDING");
                dto.setPaidAt(ins.getPaidAt());
                dto.setTransactionId(ins.getTransactionId());
                dto.setMembershipId(membership.getId());
                dto.setChitPlanName(membership.getChitPlan().getName());

                // ✅ Notes visibility
                dto.setAdminNotes(ins.getAdminNotes());
                dto.setNotes(ins.getRequestNotes());
                dto.setRequestedAt(ins.getRequestedAt());
                dto.setMemberName(membership.getUser() != null ? membership.getUser().getFullName() : null);

                response.add(dto);
            }
        }
        return ResponseEntity.ok(response);
    }

    // ✅ Frontend uses this endpoint (return DTO now for PARTIAL + notes + remaining)
    @GetMapping("/member/installments/pending")
    public ResponseEntity<List<InstallmentResponseDto>> getPendingInstallments(Authentication authentication) {

        String email = authentication.getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Installment> installments =
                installmentRepository.findPendingByUserId(user.getId());

        // 🔥 FILTER OUT REMOVED MEMBERSHIPS (null-safe + case-insensitive)
        List<Installment> filtered = installments.stream()
                .filter(i -> {
                    ChitMembership m = i.getMembership();
                    return m != null &&
                            m.getStatus() != null &&
                            "ACTIVE".equalsIgnoreCase(m.getStatus());
                })
                .toList();

        List<InstallmentResponseDto> response = new ArrayList<>();
        for (Installment ins : filtered) {
            ChitMembership membership = ins.getMembership();

            double due = ins.getAmountDue() != null ? ins.getAmountDue() : 0.0;
            double paid = ins.getAmountPaid() != null ? ins.getAmountPaid() : 0.0;
            double remaining = Math.max(due - paid, 0.0);

            InstallmentResponseDto dto = new InstallmentResponseDto();
            dto.setId(ins.getId());
            dto.setMonthNo(ins.getMonthNo() != null ? ins.getMonthNo() : 0);
            dto.setDueDate(ins.getDueDate());
            dto.setAmountDue(due);
            dto.setAmountPaid(paid);
            dto.setRemainingAmount(remaining);
            dto.setPaymentStatus(ins.getPaymentStatus() != null ? ins.getPaymentStatus() : "PENDING");
            dto.setPaidAt(ins.getPaidAt());
            dto.setTransactionId(ins.getTransactionId());
            dto.setMembershipId(membership != null ? membership.getId() : null);
            dto.setChitPlanName(membership != null && membership.getChitPlan() != null ? membership.getChitPlan().getName() : null);

            // ✅ Notes visibility
            dto.setAdminNotes(ins.getAdminNotes());
            dto.setNotes(ins.getRequestNotes());
            dto.setRequestedAt(ins.getRequestedAt());
            dto.setMemberName(membership != null && membership.getUser() != null ? membership.getUser().getFullName() : null);

            response.add(dto);
        }

        return ResponseEntity.ok(response);
    }

    // ✅ FIXED: Member Submit Payment logic
    @PostMapping("/member/installments/{installmentId}/request-payment")
    public ResponseEntity<?> requestPayment(
            @PathVariable Long installmentId,
            @RequestBody PaymentRequestDto req,
            Authentication authentication) {

        String email = authentication.getName();
        Installment installment = installmentRepository.findById(installmentId)
                .orElseThrow(() -> new RuntimeException("Installment not found"));

        // 🔥 Bulletproof status check (BEFORE any other checks)
        ChitMembership membership = installment.getMembership();
        if (Boolean.TRUE.equals(membership.getChitPlan().getDeleted())) {
            return ResponseEntity
                    .status(403)
                    .body("This plan is deleted. Payment not allowed.");
        }

        if (membership.getStatus() == null ||
                !"ACTIVE".equalsIgnoreCase(membership.getStatus())) {
            return ResponseEntity
                    .status(403)
                    .body("You are removed from this plan. Payment not allowed.");
        }

        User loggedInUser = userRepository.findByEmail(email).orElseThrow();
        if (!installment.getMembership().getUser().getId().equals(loggedInUser.getId())) {
            return ResponseEntity.status(403).body("Unauthorized access");
        }

        if ("PAID".equals(installment.getPaymentStatus())) {
            return ResponseEntity.badRequest().body("Installment already paid");
        }

        installment.setPaymentStatus("REQUESTED");
        installment.setRequestNotes(req.getNotes());
        installment.setRequestedAt(LocalDateTime.now());
        installmentRepository.save(installment);

        auditService.record("installments", installment.getId(), "REQUEST_PAYMENT",
                "PENDING", "Member requested payment: " + req.getNotes(), email);

        smsService.sendSms(installment.getMembership().getUser().getPhone(),
                "Payment request submitted for Month " + installment.getMonthNo());

        return ResponseEntity.ok("Payment status updated to REQUESTED");
    }

    // ========================= ADMIN =========================

    @PostMapping("/admin/installments/{id}/mark-paid")
    @Transactional
    public ResponseEntity<?> adminMarkPaid(
            @PathVariable Long id,
            @RequestParam double amount,

            // ✅ Existing field (working)
            @RequestParam(required = false) String adminNotes,

            // ✅ NEW: Optional paid date to support past payment entry
            // If not passed, old behavior continues (LocalDate.now())
            @RequestParam(required = false) LocalDate paidDate,

            Authentication authentication) {

        Installment ins = installmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Installment not found"));

        String oldValue = ins.getPaymentStatus();

        // 🛑 HARD IDENTITY GUARD (prevents double click + duplicate SMS/Email)
        if (oldValue != null && "PAID".equalsIgnoreCase(oldValue)) {
            return ResponseEntity.badRequest().body("Installment already fully paid");
        }
        ChitMembership membership = ins.getMembership();
        if (Boolean.TRUE.equals(membership.getChitPlan().getDeleted())) {
            return ResponseEntity
                    .status(403)
                    .body("This plan is deleted. Payment not allowed.");
        }

        // 🛑 BLOCK REMOVED MEMBERS
        if (membership == null ||
                membership.getStatus() == null ||
                !"ACTIVE".equalsIgnoreCase(membership.getStatus())) {
            return ResponseEntity.status(403)
                    .body("Member is removed. Payment not allowed.");
        }

        double alreadyPaid = ins.getAmountPaid() != null ? ins.getAmountPaid() : 0.0;
        double due = ins.getAmountDue() != null ? ins.getAmountDue() : 0.0;
        double paidNow = amount;

        if (paidNow <= 0) {
            return ResponseEntity.badRequest().body("Amount must be greater than 0");
        }

        double newTotalPaid = alreadyPaid + paidNow;

        if (newTotalPaid > due) {
            return ResponseEntity.badRequest().body("Payment exceeds due amount");
        }

        ins.setAmountPaid(newTotalPaid);
        ins.setAdminNotes(adminNotes);

        boolean fullyPaid = Math.abs(newTotalPaid - due) < 0.0001;

        if (fullyPaid) {
            String txnId = TransactionUtil.generateTxnId();
            ins.setTransactionId(txnId);

            // ✅ Use given paidDate if admin entered it, else fallback to today
            LocalDate finalPaidDate = (paidDate != null) ? paidDate : LocalDate.now();
            ins.setPaidDate(finalPaidDate);

            ins.setPaymentStatus("PAID");
            installmentRepository.saveAndFlush(ins);

            auditService.record("installments", ins.getId(), "MARK_PAID",
                    oldValue, "Admin paid ₹" + paidNow + ", Total paid ₹" + newTotalPaid,
                    authentication.getName());

            try {
                List<Installment> allIns = installmentRepository
                        .findByMembershipIdOrderByMonthNoAsc(ins.getMembership().getId());
                long totalMonths = ins.getMembership().getChitPlan().getTotalMonths();
                long paidMonths = allIns.stream().filter(i -> "PAID".equals(i.getPaymentStatus())).count();
                double totalPaidAmount = allIns.stream()
                        .filter(i -> "PAID".equals(i.getPaymentStatus()) && i.getAmountPaid() != null)
                        .mapToDouble(Installment::getAmountPaid)
                        .sum();
                double totalPendingAmount = allIns.stream()
                        .filter(i -> !"PAID".equals(i.getPaymentStatus()))
                        .mapToDouble(Installment::getAmountDue)
                        .sum();

                byte[] pdf = pdfService.generatePaymentReceipt(
                        ins, paidMonths, totalMonths, totalPaidAmount, totalPendingAmount
                );

                // ✅ ASYNC EMAIL/SMS (same content will be built inside NotificationService)
                notificationService.sendPaymentReceiptAsync(ins, paidNow, txnId, pdf);

            } catch (Exception e) {
                System.err.println("Communication failed: " + e.getMessage());
            }

            return ResponseEntity.ok(ins);
        } else {
            // ✅ PARTIAL PAYMENT (now sends partial SMS + partial email)
            ins.setPaymentStatus("PARTIAL");
            installmentRepository.saveAndFlush(ins);

            auditService.record("installments", ins.getId(), "MARK_PAID",
                    oldValue, "Admin recorded PARTIAL payment ₹" + paidNow +
                            ", Total paid ₹" + newTotalPaid + ", Due ₹" + due,
                    authentication.getName());

            double remaining = Math.max(due - newTotalPaid, 0.0);

            try {
                // ✅ ASYNC EMAIL/SMS (same content will be built inside NotificationService)
                notificationService.sendPartialPaymentAsync(ins, paidNow, newTotalPaid, remaining, adminNotes);
            } catch (Exception e) {
                System.err.println("Partial communication failed: " + e.getMessage());
            }

            return ResponseEntity.ok(ins);
        }
    }

    @GetMapping("/admin/installments/{id}/receipt")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id) {
        Installment ins = installmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Installment not found"));

        List<Installment> allIns = installmentRepository.findByMembershipIdOrderByMonthNoAsc(ins.getMembership().getId());
        long totalMonths = ins.getMembership().getChitPlan().getTotalMonths();
        long paidMonths = allIns.stream().filter(i -> "PAID".equals(i.getPaymentStatus())).count();
        double totalPaidAmount = allIns.stream()
                .filter(i -> "PAID".equals(i.getPaymentStatus()) && i.getAmountPaid() != null)
                .mapToDouble(Installment::getAmountPaid)
                .sum();
        double totalPendingAmount = allIns.stream()
                .filter(i -> !"PAID".equals(i.getPaymentStatus()))
                .mapToDouble(Installment::getAmountDue)
                .sum();

        byte[] pdf = pdfService.generatePaymentReceipt(ins, paidMonths, totalMonths, totalPaidAmount, totalPendingAmount);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receipt_month_" + ins.getMonthNo() + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/admin/installments/{id}/update-amount")
    public ResponseEntity<?> updateInstallmentAmount(@PathVariable Long id, @RequestParam double newAmount) {
        Installment ins = installmentRepository.findById(id).orElseThrow(() -> new RuntimeException("Installment not found"));
        if ("PAID".equals(ins.getPaymentStatus())) {
            return ResponseEntity.badRequest().body("Cannot change amount for a PAID installment");
        }
        ins.setAmountDue(newAmount);
        installmentRepository.save(ins);
        return ResponseEntity.ok(ins);
    }

    @PostMapping("/admin/memberships/{membershipId}/update-future-amount")
    public ResponseEntity<?> updateFutureInstallmentsAmount(
            @PathVariable Long membershipId, @RequestParam int fromMonth, @RequestParam double newAmount) {
        List<Installment> installments = installmentRepository.findByMembershipIdOrderByMonthNoAsc(membershipId);
        for (Installment ins : installments) {
            if (ins.getMonthNo() > fromMonth && "PENDING".equals(ins.getPaymentStatus())) {
                ins.setAmountDue(newAmount);
            }
        }
        installmentRepository.saveAll(installments);
        return ResponseEntity.ok("Future installments updated successfully");
    }
}
