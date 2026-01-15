package com.example.chitapp.controller;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import com.example.chitapp.service.AuditService;
import com.example.chitapp.service.SmsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin/payouts")
public class PayoutController {

    private final PayoutRepository payoutRepository;
    private final UserRepository userRepository;
    private final ChitPlanRepository planRepository;
    private final AuditService auditService;
    private final SmsService smsService;

    public PayoutController(PayoutRepository payoutRepository,
                            UserRepository userRepository,
                            ChitPlanRepository planRepository,
                            AuditService auditService,
                            SmsService smsService) {
        this.payoutRepository = payoutRepository;
        this.userRepository = userRepository;
        this.planRepository = planRepository;
        this.auditService = auditService;
        this.smsService = smsService;
    }

    @PostMapping("/distribute")
    public ResponseEntity<?> distributeMoney(@RequestBody PayoutRequest req,
                                             Authentication authentication) {

        Optional<User> userOpt = userRepository.findById(req.getMemberId());
        Optional<ChitPlan> planOpt = planRepository.findById(req.getPlanId());

        if (userOpt.isEmpty() || planOpt.isEmpty())
            return ResponseEntity.badRequest().body("Invalid member or plan");

        // prevent double payout
        if (payoutRepository.findByChitPlanIdAndMemberId(req.getPlanId(), req.getMemberId()).isPresent()) {
            return ResponseEntity.badRequest().body("Payout already done for this member");
        }

        // ✅ NEW: allow admin to store past payout date
        LocalDate payoutDate = req.getPayoutDate() != null ? req.getPayoutDate() : LocalDate.now();

        Payout payout = Payout.builder()
                .member(userOpt.get())
                .chitPlan(planOpt.get())
                .amount(req.getAmount())
                .reason(req.getReason())
                .remarks(req.getRemarks())
                .payoutDate(payoutDate)
                .build();

        payoutRepository.save(payout);

        auditService.record(
                "payouts",
                payout.getId(),
                "DISTRIBUTE",
                null,
                payout.toString(),
                authentication.getName()
        );

        // SMS
        smsService.sendSms(
                userOpt.get().getPhone(),
                "You have received ₹" + req.getAmount() +
                        " from chit plan " + planOpt.get().getName()
        );

        return ResponseEntity.ok(payout);
    }

    public static class PayoutRequest {
        private Long planId;
        private Long memberId;
        private Double amount;
        private String reason;
        private String remarks;

        // ✅ NEW
        private LocalDate payoutDate;

        public Long getPlanId() { return planId; }
        public void setPlanId(Long planId) { this.planId = planId; }

        public Long getMemberId() { return memberId; }
        public void setMemberId(Long memberId) { this.memberId = memberId; }

        public Double getAmount() { return amount; }
        public void setAmount(Double amount) { this.amount = amount; }

        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }

        public String getRemarks() { return remarks; }
        public void setRemarks(String remarks) { this.remarks = remarks; }

        public LocalDate getPayoutDate() { return payoutDate; }
        public void setPayoutDate(LocalDate payoutDate) { this.payoutDate = payoutDate; }
    }
}
