package com.example.chitapp.controller;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import com.example.chitapp.service.HistoryService;
import com.example.chitapp.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/member")
@RequiredArgsConstructor
public class MemberController {

    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final ChitAuctionRepository auctionRepository;
    private final ChitPlanRepository planRepository;
    private final UserRepository userRepository;
    private final ReportService reportService;

    @Autowired
    private HistoryService historyService;

    // --- PLAN & INSTALLMENT VIEWS ---

    @GetMapping("/my-plans")
    public ResponseEntity<?> getMyPlans(Principal principal) {
        User user = getUser(principal);
        // ✅ FIXED: Only shows ACTIVE plans
        return ResponseEntity.ok(membershipRepository.findAllByUserIdAndStatus(user.getId(), "ACTIVE"));
    }


    /**
     * ✅ UPDATED (no breaking URL change):
     * Return only required fields + notes so member UI can show them safely.
     */
    @GetMapping("/memberships/{membershipId}/my-installments")
    public ResponseEntity<?> getMyInstallments(@PathVariable Long membershipId, Principal principal) {
        User user = getUser(principal);

        // ✅ Security: block viewing someone else membership
        ChitMembership membership = membershipRepository.findById(membershipId)
                .orElseThrow(() -> new RuntimeException("Membership not found"));
        if (!membership.getUser().getId().equals(user.getId())) {
            return ResponseEntity.status(403).body("Forbidden");
        }

        List<Installment> list = installmentRepository.findByMembershipIdWithPlan(membershipId);

        List<Map<String, Object>> response = list.stream().map(i -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", i.getId());
            map.put("monthNo", i.getMonthNo());
            map.put("dueDate", i.getDueDate());
            map.put("amountDue", i.getAmountDue() != null ? i.getAmountDue() : 0.0);
            map.put("amountPaid", i.getAmountPaid() != null ? i.getAmountPaid() : 0.0);
            map.put("dividendEarned", i.getDividendEarned() != null ? i.getDividendEarned() : 0.0);
            map.put("paymentStatus", i.getPaymentStatus());

            // ✅ Notes (to display in MemberInstallmentTable & MemberHistory)
            map.put("requestNotes", i.getRequestNotes());
            map.put("requestedAt", i.getRequestedAt());
            map.put("adminNotes", i.getAdminNotes());

            // helpful extra
            map.put("transactionId", i.getTransactionId());
            map.put("paidDate", i.getPaidDate());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    // --- HISTORY & PAYMENTS ---

    @GetMapping("/my-history")
    public ResponseEntity<?> getMyHistory(Principal principal) {
        return ResponseEntity.ok(historyService.getMemberHistory(principal.getName()));
    }

    @GetMapping("/payments")
    public ResponseEntity<?> getMyPayments(Principal principal) {
        User user = getUser(principal);

        // ✅ ONLY ACTIVE MEMBERSHIPS
        List<Installment> installments = installmentRepository.findByMembershipUserId(user.getId())
                .stream()
                .filter(i -> "ACTIVE".equals(i.getMembership().getStatus()) || i.getMembership().getStatus() == null)
                .collect(Collectors.toList());

        return ResponseEntity.ok(installments);
    }


    /**
     * ✅ ENABLE: Used by MemberInstallmentTable "Submit Payment"
     * Member sends Transaction ID / notes -> status becomes REQUESTED.
     */
//    @PostMapping("/installments/{id}/request-payment")
//    public ResponseEntity<?> requestPayment(@PathVariable Long id,
//                                            @RequestBody Map<String, String> body,
//                                            Principal principal) {
//
//        User user = getUser(principal);
//
//        String notes = body != null ? body.get("notes") : null;
//        if (notes == null || notes.trim().isEmpty()) {
//            return ResponseEntity.badRequest().body("notes is required");
//        }
//
//        return installmentRepository.findById(id)
//                .map(i -> {
//                    // ✅ Security: only owner can request
//                    if (i.getMembership() == null || i.getMembership().getUser() == null ||
//                            !i.getMembership().getUser().getId().equals(user.getId())) {
//                        return ResponseEntity.status(403).body("Forbidden");
//                    }
//
//                    // prevent re-request spam
//                    if ("PAID".equalsIgnoreCase(i.getPaymentStatus())) {
//                        return ResponseEntity.badRequest().body("Installment already PAID");
//                    }
//
//                    i.setPaymentStatus("REQUESTED");
//                    i.setRequestNotes(notes);
//                    i.setRequestedAt(LocalDateTime.now());
//
//                    installmentRepository.save(i);
//                    return ResponseEntity.ok("Payment request submitted for approval");
//                })
//                .orElse(ResponseEntity.notFound().build());
//    }

    // --- PROFILE MANAGEMENT ---

    @GetMapping("/profile")
    public ResponseEntity<?> getMyProfile(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .map(user -> {
                    Map<String, Object> profile = new HashMap<>();
                    profile.put("fullName", user.getFullName());
                    profile.put("email", user.getEmail());
                    profile.put("phone", user.getPhone());
                    profile.put("role", user.getRole());
                    profile.put("profileImageUrl", user.getProfileImageUrl());
                    return ResponseEntity.ok(profile);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/profile/update")
    public ResponseEntity<?> updateProfile(@RequestBody Map<String, String> updates, Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .map(user -> {
                    if (updates.containsKey("fullName")) user.setFullName(updates.get("fullName"));
                    if (updates.containsKey("phone")) user.setPhone(updates.get("phone"));
                    userRepository.save(user);
                    return ResponseEntity.ok("Profile updated successfully");
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // --- REPORTS ---

    @GetMapping("/report/passbook")
    public ResponseEntity<byte[]> downloadPassbook(Principal principal) {
        if (principal == null) return ResponseEntity.status(401).build();
        try {
            byte[] pdfContent = reportService.generatePassbookPdf(principal.getName());
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=passbook.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(pdfContent);
        } catch (Exception e) {
            return ResponseEntity.status(500).build();
        }
    }

    // --- AUCTIONS ---

    @PostMapping("/auctions/request")
    public ResponseEntity<?> requestAuction(@RequestBody Map<String, Object> payload, Principal principal) {
        Long planId = Long.valueOf(payload.get("planId").toString());
        Integer monthNo = (Integer) payload.get("monthNo");

        ChitPlan plan = planRepository.findById(planId).orElseThrow();

        ChitAuction req = new ChitAuction();
        req.setUser(getUser(principal));
        req.setChitPlan(plan);
        req.setMonthNo(monthNo);
        req.setRequestedAt(LocalDateTime.now());
        req.setStatus("REQUESTED");

        if ("FIXED".equals(plan.getPlanType())) {
            req.setBidAmount(0.0);
        } else {
            Double bidAmount = Double.valueOf(payload.get("bidAmount").toString());
            req.setBidAmount(bidAmount);
        }

        auctionRepository.save(req);
        return ResponseEntity.ok("Bid/Lifting request submitted");
    }

    private User getUser(Principal principal) {
        return userRepository.findByEmail(principal.getName())
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}
