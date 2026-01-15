package com.example.chitapp.controller;

import com.example.chitapp.dto.AdminMembershipInstallmentDto;
import com.example.chitapp.dto.AdminPendingInstallmentDto;
import com.example.chitapp.dto.InstallmentResponseDto;
//import com.example.chitapp.dto.UserDeleteAnalysisDto;
import com.example.chitapp.dto.UserDeletionAnalysisDto;
import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import com.example.chitapp.service.*;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;


import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.*;

//@RequiredArgsConstructor
@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final PasswordEncoder passwordEncoder;
    private final NotificationConfigRepository configRepository;
    private final InstallmentRepository installmentRepository;
    private final SmsService smsService;
    private final EmailService emailService;
    private final PdfService pdfService;
    private final ChitMembershipRepository membershipRepository;
    private final ChitPlanRepository chitPlanRepository;
    private final UserRepository userRepository;
    private final ChitAuctionRepository auctionRepository;
    private final AuctionService auctionService; // Add this line here
    private final UserDeletionAnalysisService analysisService;
    private final UserService userService;

    public AdminController(NotificationConfigRepository configRepository,
                           InstallmentRepository installmentRepository,
                           SmsService smsService,
                           EmailService emailService,
                           PdfService pdfService,
                           ChitMembershipRepository membershipRepository,
                           ChitPlanRepository chitPlanRepository,
                           UserRepository userRepository,
                           ChitAuctionRepository auctionRepository,
                           AuctionService auctionService,
                           PasswordEncoder passwordEncoder,
                           UserDeletionAnalysisService analysisService,
                           UserService userService) {
        this.configRepository = configRepository;
        this.installmentRepository = installmentRepository;
        this.smsService = smsService;
        this.emailService = emailService;
        this.pdfService = pdfService;
        this.membershipRepository = membershipRepository;
        this.chitPlanRepository = chitPlanRepository;
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.passwordEncoder = passwordEncoder;
        this.analysisService=analysisService;
        this.userService = userService;
    }

    // ===================== PASSWORD HASH ENDPOINT =====================
    //    @GetMapping("/get-hash")
    //    public ResponseEntity<?> getHash(@RequestParam(required = false) String password) {
    //        try {
    //            String inputPassword = (password != null && !password.isEmpty()) ? password : "admin123";
    //            String hashedPassword = passwordEncoder.encode(inputPassword);
    //            return ResponseEntity.ok(Map.of(
    //                    "hashedPassword", hashedPassword,
    //                    "rawPassword", inputPassword,
    //                    "message", "Password hashed successfully"
    //            ));
    //        } catch (Exception e) {
    //            return ResponseEntity.badRequest().body(Map.of(
    //                    "error", "Failed to hash password: " + e.getMessage()
    //            ));
    //        }
    //   }

    // Simple DTO for plan creation
    @Data
    public static class PlanRequest {
        private String name;
        private String planType;            // "FIXED" / "AUCTION" (optional, if you send)
        private Double baseInstallment;     // previously "installmentAmount"
        private Double postLiftInstallment; // optional
        private Integer totalMonths;
        private String startDate;           // ISO string: "2025-01-01"
        private Integer dueDay;             // optional
        private Integer bidDay;             // optional
        private String fixedBidChart;       // for fixed plans, optional
    }

    // ===================== DASHBOARD =====================
    @GetMapping("/dashboard")
    public ResponseEntity<?> getAdminDashboard() {
        // 1. Fetch the actual list of pending requests
        List<ChitAuction> pendingLifts = auctionRepository.findByStatus("PENDING");

        // 2. Add 'pendingLifts' to the map so React can see it
        return ResponseEntity.ok(Map.of(
                "totalUsers", userRepository.count(),
                "totalPlans", chitPlanRepository.count(),
                "totalMemberships", membershipRepository.count(),
                "pendingLifts", pendingLifts  // <--- This fills your table
        ));
    }
    // ===================== FETCH ALL PLANS (For Dropdowns/Reports) =====================
    @GetMapping("/plans")
    public ResponseEntity<List<ChitPlan>> getAllPlans() {
        // This allows the frontend to populate the plan selection dropdown
        return ResponseEntity.ok(chitPlanRepository.findAll());
    }

    // ===================== CHIT PLANS =====================
    @PostMapping("/chit-plans")
    public ResponseEntity<?> createChitPlan(@RequestBody PlanRequest request) {
        // 1. Validations (already good, just adding a small safety for installments)
        if (request.getBaseInstallment() == null || request.getBaseInstallment() <= 0) {
            return ResponseEntity.badRequest().body("Valid Base installment is required");
        }

        ChitPlan plan = new ChitPlan();
        plan.setName(request.getName());
        plan.setPlanType(request.getPlanType() != null ? request.getPlanType() : "AUCTION");
        plan.setBaseInstallment(request.getBaseInstallment());

        // Safety: If postLift isn't sent, default to baseInstallment
        plan.setPostLiftInstallment(request.getPostLiftInstallment() != null ?
                request.getPostLiftInstallment() : request.getBaseInstallment());

        plan.setTotalMonths(request.getTotalMonths());
        plan.setStartDate(LocalDate.parse(request.getStartDate()));

        // Set default days if null
        plan.setDueDay(request.getDueDay() != null ? request.getDueDay() : 10);
        plan.setBidDay(request.getBidDay() != null ? request.getBidDay() : 15);

        plan.setFixedBidChart(request.getFixedBidChart());
        plan.setStatus("RUNNING");

        return ResponseEntity.ok(chitPlanRepository.save(plan));
    }

    // ===================== NOTIFICATION CONFIG =====================
    @PostMapping("/notification-config")
    public ResponseEntity<?> setNotificationConfig(@RequestBody NotificationConfig cfg) {
        configRepository.deleteAll();
        return ResponseEntity.ok(configRepository.save(cfg));
    }

    // ===================== ALL MEMBERS =====================
    @GetMapping("/members")
    public ResponseEntity<?> getAllMembers() {
        List<ChitMembership> memberships = membershipRepository.findAll();
        List<Map<String, Object>> response = new ArrayList<>();

        for (ChitMembership m : memberships) {
            Map<String, Object> map = new HashMap<>();
            map.put("membershipId", m.getId());
            map.put("userId", m.getUser().getId());
            map.put("fullName", m.getUser().getFullName());
            map.put("email", m.getUser().getEmail());
            map.put("phone", m.getUser().getPhone());
            map.put("planName", m.getChitPlan().getName());
            map.put("joinDate", m.getJoinDate());
            map.put("status", m.getStatus() != null ? m.getStatus() : "ACTIVE");
            response.add(map);
        }
        return ResponseEntity.ok(response);
    }

    // ===================== PLAN SPECIFIC MEMBERS (TABLE) =====================
    @GetMapping("/chits/{planId}/details-members")
    public ResponseEntity<List<Map<String, Object>>> getPlanMembers(@PathVariable Long planId) {
        List<ChitMembership> memberships = membershipRepository.findByChitPlanId(planId);
        List<Map<String, Object>> response = new ArrayList<>();

        for (ChitMembership m : memberships) {
            Map<String, Object> map = new HashMap<>();
            map.put("membershipId", m.getId());
            map.put("userId", m.getUser().getId());
            map.put("fullName", m.getUser().getFullName());
            map.put("phone", m.getUser().getPhone());
            map.put("email", m.getUser().getEmail());
            map.put("status", m.getStatus() == null ? "ACTIVE" : m.getStatus());
            response.add(map);
        }
        return ResponseEntity.ok(response);
    }

    // ===================== AVAILABLE MEMBERS (DROPDOWN) =====================
    @GetMapping("/chits/{planId}/available-members")
    public ResponseEntity<List<Map<String, Object>>> getAvailableMembers(@PathVariable Long planId) {
        List<User> users = userRepository.findAvailableMembersForPlan(planId);
        List<Map<String, Object>> response = new ArrayList<>();

        for (User u : users) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", u.getId());
            map.put("fullName", u.getFullName());
            map.put("email", u.getEmail());
            map.put("phone", u.getPhone());
            response.add(map);
        }
        return ResponseEntity.ok(response);
    }

    // ===================== INSTALLMENT REQUESTS =====================
    @GetMapping("/installments/requests/requested")
    public ResponseEntity<List<InstallmentResponseDto>> getRequestedInstallments() {
        List<Installment> requested = installmentRepository.findByPaymentStatusWithDetails("REQUESTED");
        List<InstallmentResponseDto> response = requested.stream().map(ins -> {
            InstallmentResponseDto dto = new InstallmentResponseDto();
            dto.setId(ins.getId());
            dto.setMonthNo(ins.getMonthNo());
            dto.setAmountDue(ins.getAmountDue());
            dto.setAmountPaid(ins.getAmountPaid() != null ? ins.getAmountPaid() : 0);
            dto.setPaymentStatus(ins.getPaymentStatus());
            dto.setMembershipId(ins.getMembership().getId());
            dto.setChitPlanName(ins.getMembership().getChitPlan().getName());
            dto.setDueDate(ins.getDueDate());
            dto.setMemberName(ins.getMembership().getUser().getFullName());
            dto.setNotes(ins.getRequestNotes());
            dto.setRequestedAt(ins.getRequestedAt());
            return dto;
        }).toList();

        return ResponseEntity.ok(response);
    }
    // ===================== ADMIN PRIVATE NOTE (per membership) =====================

    // Get admin note for a member in this plan (admin-only usage)
    @GetMapping("/memberships/{membershipId}/admin-note")
    public ResponseEntity<?> getMembershipAdminNote(@PathVariable Long membershipId) {

        ChitMembership m = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new RuntimeException("Membership not found"));

        return ResponseEntity.ok(Map.of(
                "membershipId", m.getId(),
                "note", m.getAdminHistoryNote() == null ? "" : m.getAdminHistoryNote(),
                "updatedAt", m.getAdminHistoryNoteUpdatedAt()
        ));
    }

    // Update admin note (long multi-line text). Visible only in admin UI.
    @PutMapping("/memberships/{membershipId}/admin-note")
    public ResponseEntity<?> updateMembershipAdminNote(@PathVariable Long membershipId,
                                                       @RequestBody Map<String, String> body,
                                                       Authentication authentication) {

        ChitMembership m = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new RuntimeException("Membership not found"));

        String note = body != null ? body.get("note") : null;
        if (note == null) note = ""; // allow clearing

        m.setAdminHistoryNote(note);
        m.setAdminHistoryNoteUpdatedAt(LocalDateTime.now());
        membershipRepository.save(m);

        // optional audit log if you want:
        // auditService.record("chit_memberships", m.getId(), "ADMIN_NOTE_UPDATE", "-", "Admin note updated", authentication.getName());

        return ResponseEntity.ok(Map.of(
                "message", "Admin note saved",
                "membershipId", m.getId(),
                "updatedAt", m.getAdminHistoryNoteUpdatedAt()
        ));
    }


    // ===================== PAYMENT APPROVAL (UPDATED WITH PDF STATS) =====================
    @PostMapping("/installments/{id}/approve")
    @Transactional
    public ResponseEntity<?> approvePayment(@PathVariable Long id,
                                            @RequestBody(required = false) Map<String, Object> body) {

        // 1. Fetch the installment with all necessary details
        Installment ins = installmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Installment not found"));

        // 2. Extract values from body or use defaults
        double paid = (body != null && body.get("amountPaid") != null)
                ? ((Number) body.get("amountPaid")).doubleValue()
                : ins.getAmountDue();

        // 3. Update the fields
        ins.setPaymentStatus("PAID");
        ins.setPaidDate(LocalDate.now());
        ins.setAmountPaid(paid);

        // 4. SAVE FIRST - This ensures PdfService sees the updated data
        ins = installmentRepository.saveAndFlush(ins);

        try {
            // ✅ UPDATED: Calculate stats for enhanced PDF
            List<Installment> history = installmentRepository.findByMembershipIdOrderByMonthNoAsc(ins.getMembership().getId());
            long totalMonths = ins.getMembership().getChitPlan().getTotalMonths();
            long paidMonthsCount = history.stream().filter(i -> "PAID".equals(i.getPaymentStatus())).count();
            double totalAmountPaid = history.stream().filter(i -> "PAID".equals(i.getPaymentStatus())).mapToDouble(Installment::getAmountPaid).sum();
            double totalAmountPending = history.stream().filter(i -> !"PAID".equals(i.getPaymentStatus())).mapToDouble(Installment::getAmountDue).sum();

            // 2. Call PDF Service with ALL 5 arguments
            byte[] pdfReceipt = pdfService.generatePaymentReceipt(ins, paidMonthsCount, totalMonths, totalAmountPaid, totalAmountPending);

            // 3. Send Notifications
            emailService.sendHtmlMailWithAttachment(
                    ins.getMembership().getUser().getEmail(),
                    "Payment Receipt - " + ins.getMembership().getChitPlan().getName(),
                    "<h3>Payment Successful ✅</h3><p>Dear Member, your payment of ₹" + String.format("%.2f", paid) + " has been received.</p>",
                    pdfReceipt,
                    "receipt_" + id + ".pdf"
            );

            smsService.sendSms(
                    ins.getMembership().getUser().getPhone(),
                    "Payment of INR " + String.format("%.2f", paid) + " confirmed. Receipt sent to email."
            );
        } catch (Exception e) {
            // Log the notification error but don't fail the payment approval
            System.err.println("Notification failed: " + e.getMessage());
        }

        return ResponseEntity.ok("Payment Approved and Enhanced Receipt Sent");
    }

    @PostMapping("/installments/{id}/reject")
    public ResponseEntity<?> rejectPayment(@PathVariable Long id) {
        Installment ins = installmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Installment not found"));
        ins.setPaymentStatus("PENDING");
        ins.setRequestNotes(null);
        installmentRepository.save(ins);
        return ResponseEntity.ok("Payment Rejected");
    }

    // ===================== MEMBERSHIP INSTALLMENTS =====================
    // ===================== MEMBERSHIP INSTALLMENTS =====================
    @GetMapping("/memberships/{membershipId}/installments")
    public ResponseEntity<?> getMembershipInstallments(@PathVariable Long membershipId) {
        if (!membershipRepository.existsById(membershipId)) {
            return ResponseEntity.notFound().build();
        }

        List<Installment> list =
                installmentRepository.findByMembershipIdWithPlan(membershipId);

        List<AdminMembershipInstallmentDto> dto = list.stream()
                .map(i -> new AdminMembershipInstallmentDto(
                        i.getId(),
                        i.getMonthNo(),
                        i.getDueDate(),
                        i.getAmountDue(),
                        i.getAmountPaid() != null ? i.getAmountPaid() : 0.0,
                        i.getPaymentStatus(),
                        i.getTransactionId(),

                        // ✅ NEW mapping
                        i.getAdminNotes(),
                        i.getRequestNotes(),
                        i.getRequestedAt(),
                        i.getPaidDate()
                ))
                .toList();

        return ResponseEntity.ok(dto);
    }


    // ===================== BIDDING / AUCTION FUNCTIONALITY =====================

    @GetMapping("/chits/{planId}/auction-requests-view")
    public ResponseEntity<?> getAuctionRequests(@PathVariable Long planId) {
        List<ChitAuction> requests = auctionRepository.findByChitPlanIdOrderByRequestedAtDesc(planId);
        return ResponseEntity.ok(requests);
    }

    @PostMapping("/chits/{planId}/finalize-auction-legacy")
    @Transactional
    public ResponseEntity<?> finalizeAuction(@PathVariable Long planId, @RequestBody Map<String, Object> payload) {
        Long auctionId = Long.valueOf(payload.get("auctionId").toString());
        Double newInstallmentAmount = Double.valueOf(payload.get("newInstallment").toString());

        ChitAuction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new RuntimeException("Auction request not found"));

        // 1. Mark this user as the winner
        auction.setStatus("WON");
        auction.setPrizeAmount(Double.valueOf(payload.get("prizeAmount").toString()));
        auctionRepository.save(auction);

        // 2. FLEXIBILITY: Update future installments for this winner
        List<Installment> futureInstallments = installmentRepository
                .findByMembershipUserIdAndMembershipChitPlanIdAndPaymentStatus(
                        auction.getUser().getId(), planId, "PENDING"
                );

        for (Installment ins : futureInstallments) {
            ins.setAmountDue(newInstallmentAmount);
        }
        installmentRepository.saveAll(futureInstallments);

        return ResponseEntity.ok("Auction finalized and winner's future installments updated successfully!");
    }

}
