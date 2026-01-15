package com.example.chitapp.controller;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import com.example.chitapp.service.EmailService;
import com.example.chitapp.service.NotificationService;
import com.example.chitapp.service.SmsService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class BidController {

    private final BidRepository bidRepository;
    private final ChitPlanRepository chitPlanRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final LockedMonthRepository lockedMonthRepository;


    // ✅ NEW: payout repository (for distributed totals cards)
    private final PayoutRepository payoutRepository;


    // keep these (no breaking), but controller will prefer NotificationService now
    private final EmailService emailService;
    private final SmsService smsService;

    private final NotificationService notificationService;

    public BidController(
            BidRepository bidRepository,
            ChitPlanRepository chitPlanRepository,
            ChitMembershipRepository membershipRepository,
            InstallmentRepository installmentRepository,
            LockedMonthRepository lockedMonthRepository,
            PayoutRepository payoutRepository,
            EmailService emailService,
            SmsService smsService,
            NotificationService notificationService
    ) {
        this.bidRepository = bidRepository;
        this.chitPlanRepository = chitPlanRepository;
        this.membershipRepository = membershipRepository;
        this.installmentRepository = installmentRepository;
        this.lockedMonthRepository = lockedMonthRepository;

        this.payoutRepository = payoutRepository;
        this.emailService = emailService;
        this.smsService = smsService;
        this.notificationService = notificationService;
    }

    // =====================================================
    // ADMIN: PLAN-WISE BIDDING OVERVIEW
    // =====================================================
    @GetMapping("/admin/chits/{planId}/bids/overview")
    public ResponseEntity<?> getPlanBiddingOverview(@PathVariable Long planId) {

        List<Bid> bids = bidRepository
                .findByChitPlanIdOrderByMonthNoAscBidDateAsc(planId);

        Map<Integer, List<Map<String, Object>>> response = new LinkedHashMap<>();

        for (Bid bid : bids) {
            response.computeIfAbsent(bid.getMonthNo(), k -> new ArrayList<>())
                    .add(Map.of(
                            "bidId", bid.getId(),
                            "membershipId", bid.getMembership().getId(),
                            "memberName", bid.getMembership().getUser().getFullName(),
                            "phone", bid.getMembership().getUser().getPhone(),
                            "status", bid.getStatus(),
                            "requestedAt", bid.getBidDate(),
                            "amount", bid.getPrizeAmount(),
                            "isWinner", Boolean.TRUE.equals(bid.getIsWinner())
                    ));
        }

        return ResponseEntity.ok(response);
    }

    // =====================================================
    // ADMIN: AVAILABLE MEMBERS (NOT LIFTED)
    // =====================================================
    @GetMapping("/admin/chits/{planId}/available-for-lift")
    public ResponseEntity<?> getAvailableForLift(@PathVariable Long planId) {
        try {
            List<ChitMembership> allMembers = membershipRepository.findByChitPlanId(planId);

            List<Map<String, Object>> eligible = allMembers.stream()
                    .filter(m -> !Boolean.TRUE.equals(m.getHasLifted()))
                    .map(m -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("membershipId", m.getId());
                        map.put("memberName", m.getUser().getFullName());
                        map.put("phone", m.getUser().getPhone());
                        return map;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(eligible);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    // =====================================================
    // MEMBER: AVAILABLE MONTHS (EXCLUDES WON + LOCKED)
    // =====================================================
    @GetMapping("/chits/{planId}/available-months-with-prizes")
    public ResponseEntity<?> getAvailableMonthsWithPrizes(@PathVariable Long planId) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        Set<Integer> wonMonths = bidRepository
                .findByChitPlanIdAndIsWinnerTrueOrderByMonthNoAsc(planId)
                .stream()
                .map(Bid::getMonthNo)
                .collect(Collectors.toSet());

        Set<Integer> lockedMonths = lockedMonthRepository
                .findByPlanIdAndIsLockedTrue(planId)
                .stream()
                .map(LockedMonth::getMonthNo)
                .collect(Collectors.toSet());

        List<Map<String, Object>> result = new ArrayList<>();

        if (plan.getAllowedBidMonths() != null) {
            for (Integer month : plan.getAllowedBidMonths()) {

                if (wonMonths.contains(month) || lockedMonths.contains(month)) {
                    continue;
                }

                double prize = "FIXED".equalsIgnoreCase(plan.getPlanType())
                        ? getAmountFromChart(plan.getFixedBidChart(), month)
                        : 0.0;

                result.add(Map.of(
                        "monthNo", month,
                        "prizeAmount", prize,
                        "label", "Month " + month + (prize > 0 ? " - ₹" + prize : " (Auction)")
                ));
            }
        }

        return ResponseEntity.ok(result);
    }

    // =====================================================
    // MEMBER: PLACE BID / LIFT REQUEST
    // =====================================================
    @PostMapping("/chits/{planId}/bids")
    public ResponseEntity<?> placeBid(
            @PathVariable Long planId,
            @RequestBody PlaceBidRequest req
    ) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));
        if (Boolean.TRUE.equals(plan.getDeleted())) {
            return ResponseEntity .status(403) .body("This plan is deleted. Action not allowed.");
        }

        ChitMembership membership = membershipRepository.findById(req.getMembershipId())
                .orElseThrow(() -> new RuntimeException("Membership not found"));

        // 🔥 NEW FIX: Block removed members (BEFORE any other logic)
        if (!"ACTIVE".equals(membership.getStatus())) {
            return ResponseEntity
                    .status(403)
                    .body("You are removed from this plan. Lift not allowed.");
        }

        if (Boolean.TRUE.equals(membership.getHasLifted())) {
            return ResponseEntity.badRequest().body("Chit already lifted for this membership");
        }

        // 🔒 Month lock enforcement
        boolean locked = lockedMonthRepository
                .findByPlanIdAndMonthNo(planId, req.getMonthNo())
                .map(LockedMonth::isLocked)
                .orElse(false);

        if (locked) {
            return ResponseEntity.badRequest().body("This month is locked by admin");
        }

        // Prevent duplicate pending request for same member/month
        boolean alreadyRequested = bidRepository
                .findByChitPlanIdAndMonthNo(planId, req.getMonthNo())
                .stream()
                .anyMatch(b ->
                        b.getMembership().getId().equals(req.getMembershipId())
                                && "PENDING".equalsIgnoreCase(b.getStatus())
                );

        if (alreadyRequested) {
            return ResponseEntity.badRequest().body("Request already pending for this month");
        }

        double prize = "FIXED".equalsIgnoreCase(plan.getPlanType())
                ? getAmountFromChart(plan.getFixedBidChart(), req.getMonthNo())
                : Optional.ofNullable(req.getBidAmount()).orElse(0.0);

        Bid bid = Bid.builder()
                .chitPlan(plan)
                .membership(membership)
                .monthNo(req.getMonthNo())
                .bidAmount("AUCTION".equalsIgnoreCase(plan.getPlanType())
                        ? req.getBidAmount() : 0.0)
                .prizeAmount(prize)
                .bidDate(LocalDateTime.now())
                .status("PENDING")
                .isWinner(false)
                .build();

        return ResponseEntity.ok(bidRepository.save(bid));
    }

    // =====================================================
    // ADMIN: LOCK / UNLOCK MONTH
    // =====================================================
    @PostMapping("/admin/chits/{planId}/toggle-lock/{monthNo}")
    public ResponseEntity<?> toggleMonthLock(
            @PathVariable Long planId,
            @PathVariable Integer monthNo,
            @RequestParam boolean lock
    ) {

        LockedMonth status = lockedMonthRepository
                .findByPlanIdAndMonthNo(planId, monthNo)
                .orElse(LockedMonth.builder()
                        .planId(planId)
                        .monthNo(monthNo)
                        .build());

        status.setLocked(lock);
        lockedMonthRepository.save(status);

        return ResponseEntity.ok(Map.of(
                "message", "Month " + monthNo + (lock ? " locked" : " unlocked")
        ));
    }

    // =====================================================
    // ADMIN: FIXED PLAN - LOCK MULTIPLE MONTHS (CHECKBOX UX)
    // =====================================================
    @PostMapping("/admin/chits/{planId}/lock-months")
    @Transactional
    public ResponseEntity<?> lockMultipleMonths(
            @PathVariable Long planId,
            @RequestBody List<Integer> monthsToLock
    ) {
        // Remove old locks
        lockedMonthRepository.deleteByPlanId(planId);

        // Add new locks
        if (monthsToLock != null) {
            for (Integer month : monthsToLock) {
                LockedMonth lm = LockedMonth.builder()
                        .planId(planId)
                        .monthNo(month)
                        .isLocked(true)
                        .build();
                lockedMonthRepository.save(lm);
            }
        }

        return ResponseEntity.ok(Map.of(
                "message", "Locked months updated",
                "lockedMonths", monthsToLock == null ? Collections.emptyList() : monthsToLock
        ));
    }

    // =====================================================
    // ADMIN: APPROVE BID / LIFT REQUEST (NOW ASYNC NOTIFY)
    // =====================================================
    @PostMapping("/admin/bids/{bidId}/approve")
    @Transactional
    public ResponseEntity<?> approveBid(@PathVariable Long bidId) {

        Bid bid = bidRepository.findById(bidId)
                .orElseThrow(() -> new RuntimeException("Bid not found"));

        // 🛑 HARD IDEMPOTENCY GUARD #1
        if (!"PENDING".equalsIgnoreCase(bid.getStatus())) {
            return ResponseEntity.badRequest().body(
                    "This bid is already processed (status = " + bid.getStatus() + ")"
            );
        }

        ChitMembership membership = bid.getMembership();

        // 🛑 HARD IDEMPOTENCY GUARD #2 (MOST IMPORTANT)
        if (Boolean.TRUE.equals(membership.getHasLifted())) {
            return ResponseEntity.badRequest().body(
                    "This membership has already lifted the chit"
            );
        }

        ChitPlan plan = bid.getChitPlan();
        if (Boolean.TRUE.equals(plan.getDeleted())) {
            return ResponseEntity
                    .status(403)
                    .body("This plan is deleted. Action not allowed.");
        }

        // ✅ APPROVE BID
        bid.setStatus("APPROVED");
        bid.setIsWinner(true);
        bid.setPayoutDate(LocalDate.now());
        bidRepository.save(bid);

        // ✅ MARK MEMBERSHIP AS LIFTED (CRITICAL FLAG)
        membership.setHasLifted(true);
        membership.setLiftedMonth(bid.getMonthNo());

        double nextEmi = plan.getPostLiftInstallment() != null
                ? plan.getPostLiftInstallment()
                : plan.getBaseInstallment();

        membership.setCurrentMonthlyInstallment(nextEmi);
        membershipRepository.save(membership);

        // ✅ UPDATE FUTURE INSTALLMENTS
        List<Installment> installments =
                installmentRepository.findByMembershipIdOrderByMonthNoAsc(membership.getId());

        for (Installment ins : installments) {
            if (ins.getMonthNo() > bid.getMonthNo()
                    && !"PAID".equalsIgnoreCase(ins.getPaymentStatus())) {
                ins.setAmountDue(nextEmi);
            }
        }
        installmentRepository.saveAll(installments);

        // ✅ NEW: create payout record (so distributed card updates)
        try {
            Long planId = plan.getId();
            Long memberId = membership.getUser().getId();

            if (payoutRepository.findByChitPlanIdAndMemberId(planId, memberId).isEmpty()) {

                Double distAmt = bid.getPrizeAmount() != null ? bid.getPrizeAmount() : 0.0;

                Payout payout = Payout.builder()
                        .member(membership.getUser())
                        .chitPlan(plan)
                        .amount(distAmt)
                        .reason("BID_WIN")
                        .remarks("Lift approved (Month " + bid.getMonthNo() + ")")
                        .payoutDate(LocalDate.now())
                        .build();

                payoutRepository.save(payout);
            }
        } catch (Exception e) {
            System.out.println("Failed to save payout entry after bid approval: " + e.getMessage());
        }

        // ✅ ASYNC notifications (moved out of controller)
        notificationService.sendBidApprovedNotifications(bid);

        return ResponseEntity.ok(Map.of("message", "Bid approved successfully."));
    }

    // =====================================================
    // ADMIN: REJECT BID
    // =====================================================
    @PostMapping("/admin/bids/{bidId}/reject")
    @Transactional
    public ResponseEntity<?> rejectBid(@PathVariable Long bidId) {
        try {
            Bid bid = bidRepository.findById(bidId)
                    .orElseThrow(() -> new RuntimeException("Bid not found"));

            if (!"PENDING".equalsIgnoreCase(bid.getStatus())) {
                return ResponseEntity.badRequest().body("Only PENDING requests can be rejected.");
            }

            bid.setStatus("REJECTED");
            bid.setIsWinner(false);
            bidRepository.save(bid);

            return ResponseEntity.ok(Map.of(
                    "message",
                    "Lift request has been rejected. The month is now available again for others."
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    // =====================================================
    // ADMIN: MANUAL LIFT (NOW ASYNC NOTIFY)
    // =====================================================
    @PostMapping("/admin/auctions/manual-assign")
    @Transactional
    public ResponseEntity<?> manualAssignWinner(@RequestBody ManualAssignRequest req) {

        ChitPlan plan = chitPlanRepository.findById(req.getPlanId())
                .orElseThrow(() -> new RuntimeException("Plan not found"));
        if (Boolean.TRUE.equals(plan.getDeleted())) {
            return ResponseEntity
                    .status(403)
                    .body("This plan is deleted. Action not allowed.");
        }

        ChitMembership membership = membershipRepository.findById(req.getMembershipId())
                .orElseThrow(() -> new RuntimeException("Membership not found"));

        if (Boolean.TRUE.equals(membership.getHasLifted())) {
            return ResponseEntity.badRequest().body("This member has already lifted.");
        }

        // 🔒 Lock check
        boolean locked = lockedMonthRepository
                .findByPlanIdAndMonthNo(req.getPlanId(), req.getMonthNo())
                .map(LockedMonth::isLocked)
                .orElse(false);

        if (locked) {
            return ResponseEntity.badRequest().body("This month is locked by admin");
        }

        double finalPrize = (req.getPrizeAmount() != null && req.getPrizeAmount() > 0)
                ? req.getPrizeAmount()
                : 0.0;

        if ("FIXED".equalsIgnoreCase(plan.getPlanType()) && finalPrize == 0.0) {
            finalPrize = getAmountFromChart(plan.getFixedBidChart(), req.getMonthNo());
        }

        Bid winningBid = Bid.builder()
                .chitPlan(plan)
                .membership(membership)
                .monthNo(req.getMonthNo())
                .bidAmount(req.getBidAmount() != null ? req.getBidAmount() : 0.0)
                .prizeAmount(finalPrize)
                .bidDate(LocalDateTime.now())
                .status("APPROVED")
                .isWinner(true)
                .payoutDate(LocalDate.now())
                .build();

        bidRepository.save(winningBid);

        membership.setHasLifted(true);
        membership.setLiftedMonth(req.getMonthNo());

        double nextEmi = plan.getPostLiftInstallment() != null
                ? plan.getPostLiftInstallment()
                : plan.getBaseInstallment();

        membership.setCurrentMonthlyInstallment(nextEmi);
        membershipRepository.save(membership);

        // Update future installments
        List<Installment> installments =
                installmentRepository.findByMembershipIdOrderByMonthNoAsc(membership.getId());

        for (Installment ins : installments) {
            if (ins.getMonthNo() > req.getMonthNo()
                    && !"PAID".equalsIgnoreCase(ins.getPaymentStatus())) {
                ins.setAmountDue(nextEmi);
            }
        }
        installmentRepository.saveAll(installments);

        // ✅ NEW: payout record for manual distribution also
        try {
            Long planId = plan.getId();
            Long memberId = membership.getUser().getId();

            if (payoutRepository.findByChitPlanIdAndMemberId(planId, memberId).isEmpty()) {

                Payout payout = Payout.builder()
                        .member(membership.getUser())
                        .chitPlan(plan)
                        .amount(finalPrize)
                        .reason("MANUAL_DISTRIBUTION")
                        .remarks("Manual lift approved (Month " + req.getMonthNo() + ")")
                        .payoutDate(LocalDate.now())
                        .build();

                payoutRepository.save(payout);
            }
        } catch (Exception e) {
            System.out.println("Failed to save payout entry after manual assign: " + e.getMessage());
        }

        // ✅ ASYNC notifications
        notificationService.sendBidApprovedNotifications(winningBid);

        return ResponseEntity.ok(Map.of("message", "Manual assignment successful."));
    }

    // =====================================================
    // UTIL
    // =====================================================
    private double getAmountFromChart(String chart, int month) {
        if (chart == null || chart.isEmpty()) return 0.0;
        try {
            return Arrays.stream(chart.split(","))
                    .map(s -> s.split(":"))
                    .filter(parts -> Integer.parseInt(parts[0].trim()) == month)
                    .map(parts -> Double.parseDouble(parts[1].trim()))
                    .findFirst()
                    .orElse(0.0);
        } catch (Exception e) {
            return 0.0;
        }
    }

    // =====================================================
    // ADMIN: GET LOCKED MONTHS (for checkbox UI)
    // =====================================================
    @GetMapping("/admin/chits/{planId}/locked-months")
    public ResponseEntity<?> getLockedMonths(@PathVariable Long planId) {
        try {
            List<Integer> locked = lockedMonthRepository.findByPlanIdAndIsLockedTrue(planId)
                    .stream()
                    .map(LockedMonth::getMonthNo)
                    .sorted()
                    .collect(Collectors.toList());

            return ResponseEntity.ok(locked);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error: " + e.getMessage());
        }
    }

    // =====================================================
    // DTOs
    // =====================================================
    public static class PlaceBidRequest {
        private Long membershipId;
        private Double bidAmount;
        private Integer monthNo;

        public Long getMembershipId() { return membershipId; }
        public void setMembershipId(Long membershipId) { this.membershipId = membershipId; }
        public Double getBidAmount() { return bidAmount; }
        public void setBidAmount(Double bidAmount) { this.bidAmount = bidAmount; }
        public Integer getMonthNo() { return monthNo; }
        public void setMonthNo(Integer monthNo) { this.monthNo = monthNo; }
    }

    public static class ManualAssignRequest {
        private Long planId;
        private Long membershipId;
        private Integer monthNo;
        private Double bidAmount;
        private Double prizeAmount;

        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }
        public Long getMembershipId() { return membershipId; }
        public void setMembershipId(Long membershipId) { this.membershipId = membershipId; }
        public Integer getMonthNo() { return monthNo; }
        public void setMonthNo(Integer monthNo) { this.monthNo = monthNo; }
        public Double getBidAmount() { return bidAmount; }
        public void setBidAmount(Double bidAmount) { this.bidAmount = bidAmount; }
        public Double getPrizeAmount() { return prizeAmount; }
        public void setPrizeAmount(Double prizeAmount) { this.prizeAmount = prizeAmount; }
    }
}
