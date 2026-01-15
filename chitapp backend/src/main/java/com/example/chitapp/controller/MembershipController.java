package com.example.chitapp.controller;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import com.example.chitapp.service.InstallmentGeneratorService;
import com.example.chitapp.service.AuctionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import com.example.chitapp.repository.PayoutRepository;
import com.example.chitapp.dto.PlanSummaryDto; // not mandatory


import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin")
public class MembershipController {

    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_REMOVED = "REMOVED";

    private final ChitPlanRepository planRepository;
    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentGeneratorService installmentGenerator;
    private final ChitAuctionRepository auctionRepository;
    private final AuctionService auctionService;
    private final InstallmentRepository installmentRepository;
    private final PayoutRepository payoutRepository;

    public MembershipController(
            ChitPlanRepository planRepository,
            UserRepository userRepository,
            ChitMembershipRepository membershipRepository,
            InstallmentGeneratorService installmentGenerator,
            ChitAuctionRepository auctionRepository,
            AuctionService auctionService,
            InstallmentRepository installmentRepository,
            PayoutRepository payoutRepository
    ) {
        this.planRepository = planRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.installmentGenerator = installmentGenerator;
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.installmentRepository = installmentRepository;
        this.payoutRepository=payoutRepository;
    }

    // ================= MEMBER DASHBOARD ENDPOINTS =================

//    @GetMapping("/my-plans")
//    public ResponseEntity<?> getMyPlans() {
//        User currentUser = getCurrentUser();
//        List<ChitMembership> memberships = membershipRepository.findByUserId(currentUser.getId());
//
//        List<Map<String, Object>> response = memberships.stream().map(m -> {
//            Map<String, Object> map = new HashMap<>();
//            map.put("membershipId", m.getId());
//            map.put("planId", m.getChitPlan().getId());
//            map.put("name", m.getChitPlan().getName());
//            map.put("planType", m.getChitPlan().getPlanType());           // ✅ added
//            map.put("fixedBidChart", m.getChitPlan().getFixedBidChart()); // ✅ added
//            map.put("installmentAmount", m.getChitPlan().getBaseInstallment());
//            map.put("joinDate", m.getJoinDate());
//            map.put("status", m.getStatus());
//            map.put("hasLifted", m.getHasLifted());                       // ✅ added (ensure field exists)
//            return map;
//        }).collect(Collectors.toList());
//
//        return ResponseEntity.ok(response);
//    }
@GetMapping("/my-plans")
public ResponseEntity<?> getMyPlans() {
    User currentUser = getCurrentUser();
    // ✅ FIXED: Only ACTIVE plans
    List<ChitMembership> memberships =
            membershipRepository.findAllByUserIdAndStatus(currentUser.getId(), "ACTIVE");

    List<Map<String, Object>> response = memberships.stream().map(m -> {
        Map<String, Object> map = new HashMap<>();
        map.put("membershipId", m.getId());
        map.put("planId", m.getChitPlan().getId());
        map.put("name", m.getChitPlan().getName());
        map.put("planType", m.getChitPlan().getPlanType());
        map.put("fixedBidChart", m.getChitPlan().getFixedBidChart());
        map.put("installmentAmount", m.getChitPlan().getBaseInstallment());
        map.put("joinDate", m.getJoinDate());
        map.put("status", m.getStatus());
        map.put("hasLifted", m.getHasLifted());
        return map;
    }).collect(Collectors.toList());

    return ResponseEntity.ok(response);
}


    @GetMapping("/memberships/{membershipId}/my-installments")
    public ResponseEntity<?> getMyInstallments(@PathVariable Long membershipId) {
        List<Installment> installments = installmentRepository.findByMembershipIdWithPlan(membershipId);

        List<Map<String, Object>> response = installments.stream().map(i -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", i.getId());
            map.put("monthNo", i.getMonthNo());
            map.put("dueDate", i.getDueDate());
            map.put("amountDue", i.getAmountDue());
            map.put("dividendEarned", i.getDividendEarned() != null ? i.getDividendEarned() : 0.0);
            map.put("paymentStatus", i.getPaymentStatus());
            map.put("amountPaid", i.getAmountPaid() != null ? i.getAmountPaid() : 0.0);
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    // ================= ADMIN MANAGEMENT ENDPOINTS =================

    /**
     * ✅ NEW: Admin endpoint for Member History page
     * Frontend calls: GET /api/admin/memberships/{membershipId}/installments
     * This includes adminNotes so "Admin Notes" column can show real values.
     */
//    @GetMapping("/memberships/{membershipId}/installments")
//    public ResponseEntity<?> getMembershipInstallmentsForAdmin(@PathVariable Long membershipId) {
//        List<Installment> installments =
//                installmentRepository.findByMembershipIdOrderByMonthNoAsc(membershipId);
//
//        List<Map<String, Object>> response = installments.stream().map(i -> {
//            Map<String, Object> map = new HashMap<>();
//            double due = i.getAmountDue() != null ? i.getAmountDue() : 0.0;
//            double paid = i.getAmountPaid() != null ? i.getAmountPaid() : 0.0;
//
//            map.put("id", i.getId());
//            map.put("monthNo", i.getMonthNo());
//            map.put("dueDate", i.getDueDate());
//            map.put("amountDue", due);
//            map.put("amountPaid", paid);
//            map.put("paymentStatus", i.getPaymentStatus());
//            map.put("transactionId", i.getTransactionId());
//            map.put("paidDate", i.getPaidDate());
//
//            // ✅ Notes (member + admin)
//            map.put("requestNotes", i.getRequestNotes());
//            map.put("requestedAt", i.getRequestedAt());
//            map.put("adminNotes", i.getAdminNotes());
//
//            return map;
//        }).collect(Collectors.toList());
//
//        return ResponseEntity.ok(response);
//    }

    @GetMapping("/chits/{planId}/members")
    public ResponseEntity<List<Map<String, Object>>> getMembersByPlan(@PathVariable Long planId) {
        List<ChitMembership> memberships = membershipRepository.findByChitPlanId(planId);

        List<Map<String, Object>> response = memberships.stream().map(m -> {
            Map<String, Object> map = new HashMap<>();
            map.put("membershipId", m.getId());
            map.put("userId", m.getUser().getId());
            map.put("fullName", m.getUser().getFullName());
            map.put("phone", m.getUser().getPhone());
            map.put("status", m.getStatus());
            map.put("joinDate", m.getJoinDate());
            return map;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @PostMapping("/chits/{planId}/assign-member")
    @Transactional
    public ResponseEntity<?> assignMemberToPlan(@PathVariable Long planId, @RequestBody AssignRequest request) {
        if (request == null || request.getMemberId() == null) {
            return ResponseEntity.badRequest().body("Member ID required");
        }

        Optional<ChitMembership> existingOpt =
                membershipRepository.findByChitPlanIdAndUserId(planId, request.getMemberId());
        if (existingOpt.isPresent()) {
            ChitMembership existing = existingOpt.get();
            if (STATUS_ACTIVE.equals(existing.getStatus())) {
                return ResponseEntity.badRequest().body("User already active");
            }
            existing.setStatus(STATUS_ACTIVE);
            existing.setJoinDate(request.getJoinDate() != null ? request.getJoinDate() : LocalDate.now());
            return ResponseEntity.ok(membershipRepository.save(existing));
        }

        ChitPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));
        User user = userRepository.findById(request.getMemberId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        ChitMembership membership = ChitMembership.builder()
                .chitPlan(plan)
                .user(user)
                .status(STATUS_ACTIVE)
                .joinDate(request.getJoinDate() != null ? request.getJoinDate() : LocalDate.now())
                .build();

        ChitMembership saved = membershipRepository.save(membership);
        installmentGenerator.generateInstallments(saved);
        return ResponseEntity.ok(saved);
    }

    @DeleteMapping("/chits/{planId}/remove-member/{membershipId}")
    @Transactional
    public ResponseEntity<?> removeMemberFromPlan(
            @PathVariable Long planId,
            @PathVariable Long membershipId
    ) {
        return membershipRepository.findById(membershipId).map(m -> {

            // 1️⃣ Mark membership REMOVED
            m.setStatus(STATUS_REMOVED);
            membershipRepository.save(m);

            // 2️⃣ CLOSE all UNPAID installments safely
            List<Installment> installments =
                    installmentRepository.findByMembershipIdOrderByMonthNoAsc(membershipId);

            for (Installment ins : installments) {
                if (!"PAID".equalsIgnoreCase(ins.getPaymentStatus())) {
                    ins.setPaymentStatus("CANCELLED");   // 🔥 KEY FIX
                }
            }

            installmentRepository.saveAll(installments);

            return ResponseEntity.ok("Member removed and installments closed");
        }).orElse(ResponseEntity.notFound().build());
    }


    // ================= AUCTION & DIVIDEND ENDPOINTS =================

    @PostMapping("/auctions/request")
    @Transactional
    public ResponseEntity<?> requestAuction(@RequestBody Map<String, Object> payload) {
        Long planId = Long.valueOf(payload.get("planId").toString());
        Integer monthNo = (Integer) payload.get("monthNo");
        Double bidAmount = payload.get("bidAmount") != null
                ? Double.valueOf(payload.get("bidAmount").toString())
                : 0.0;

        ChitPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        ChitAuction req = new ChitAuction();
        req.setUser(getCurrentUser());
        req.setChitPlan(plan);
        req.setMonthNo(monthNo);
        req.setBidAmount(bidAmount);
        req.setRequestedAt(LocalDateTime.now());
        req.setStatus("REQUESTED");

        auctionRepository.save(req);
        return ResponseEntity.ok("Request submitted");
    }

    @GetMapping("/chits/{planId}/auction-requests")
    public ResponseEntity<?> getAuctionRequests(@PathVariable Long planId) {
        return ResponseEntity.ok(
                auctionRepository.findByChitPlanIdOrderByRequestedAtDesc(planId));
    }

    @PostMapping("/auctions/{auctionId}/finalize")
    public ResponseEntity<?> finalizeAuction(@PathVariable Long auctionId) {
        return ResponseEntity.ok(auctionService.finalizeWinner(auctionId));
    }

    @GetMapping("/auctions/{auctionId}/report")
    public ResponseEntity<byte[]> downloadAuctionReport(@PathVariable Long auctionId) {
        byte[] pdf = auctionService.getAuctionReport(auctionId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=auction_report.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    public static class AssignRequest {
        private Long memberId;
        private LocalDate joinDate;

        public Long getMemberId() {
            return memberId;
        }

        public void setMemberId(Long memberId) {
            this.memberId = memberId;
        }

        public LocalDate getJoinDate() {
            return joinDate;
        }

        public void setJoinDate(LocalDate joinDate) {
            this.joinDate = joinDate;
        }
    }

    private User getCurrentUser() {
        Object principal = SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
        String email;

        if (principal instanceof UserDetails) {
            email = ((UserDetails) principal).getUsername();
        } else {
            email = principal.toString();
        }

        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));
    }

    // ✅ NEW: Members Summary Totals for Admin Members Page
    @GetMapping("/chits/{planId}/members/summary")
    public ResponseEntity<?> getMembersSummary(@PathVariable Long planId) {

        ChitPlan plan = planRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        long totalMembers = membershipRepository.countByChitPlanIdAndStatus(planId, "ACTIVE");

        Double collectedDb = installmentRepository.sumTotalCollectedByPlan(planId);
        double totalCollected = collectedDb != null ? collectedDb : 0.0;

        Double distributedDb = payoutRepository.sumDistributedByPlan(planId);
        double totalDistributed = distributedDb != null ? distributedDb : 0.0;

        // ✅ earned = collected - distributed
        double totalEarned = totalCollected - totalDistributed;

        double baseInstallment = plan.getBaseInstallment() != null ? plan.getBaseInstallment() : 0.0;
        long totalMonths = plan.getTotalMonths() != null ? plan.getTotalMonths() : 0;

        double expectedTotal = baseInstallment * totalMonths * totalMembers;

        // ✅ pending = expected - collected
        double totalPending = Math.max(expectedTotal - totalCollected, 0.0);

        Map<String, Object> response = new HashMap<>();
        response.put("totalMembers", totalMembers);
        response.put("totalCollected", totalCollected);
        response.put("totalDistributed", totalDistributed);
        response.put("totalEarned", totalEarned);
        response.put("totalPending", totalPending);

        return ResponseEntity.ok(response);
    }



}
