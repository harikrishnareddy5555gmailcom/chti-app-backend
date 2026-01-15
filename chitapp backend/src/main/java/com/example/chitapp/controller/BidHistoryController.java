package com.example.chitapp.controller;

import com.example.chitapp.entity.User;
import com.example.chitapp.entity.Bid;
import com.example.chitapp.repository.BidRepository;
import com.example.chitapp.repository.ChitMembershipRepository;
import com.example.chitapp.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class BidHistoryController {

    private final BidRepository bidRepository;
    private final UserRepository userRepository;
    private final ChitMembershipRepository membershipRepository;

    public BidHistoryController(BidRepository bidRepository,
                                UserRepository userRepository,
                                ChitMembershipRepository membershipRepository) {
        this.bidRepository = bidRepository;
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
    }

    /**
     * Member View: See their own request history
     */
    @GetMapping("/member/bids")
    public ResponseEntity<?> memberBids(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();
        var memberships = membershipRepository.findByUserId(user.getId());

        List<Bid> bids = memberships.stream()
                .flatMap(m -> bidRepository.findByMembershipId(m.getId()).stream())
                .collect(Collectors.toList());

        return ResponseEntity.ok(formatBids(bids));
    }

    /**
     * Admin View: See ALL Pending requests across all plans
     */
    @GetMapping("/admin/bids/pending")
    public ResponseEntity<?> getAllPendingRequests() {
        List<Bid> pendingBids = bidRepository.findByStatus("PENDING");
        return ResponseEntity.ok(formatBids(pendingBids));
    }

    /**
     * NEW: Admin View: See Pending requests for a SPECIFIC plan
     * Use this in the Plan Details page to show requests just for that plan.
     */
    @GetMapping("/admin/chits/{planId}/bids/pending")
    public ResponseEntity<?> getPendingRequestsByPlan(@PathVariable Long planId) {
        List<Bid> bids = bidRepository.findAll().stream()
                .filter(b -> b.getChitPlan().getId().equals(planId) && "PENDING".equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(formatBids(bids));
    }

    /**
     * Admin View: History of all approved winners (The "Lift History" table)
     */
    @GetMapping("/admin/bids")
    public ResponseEntity<?> allBids() {
        // Return only approved winners for the history log
        List<Bid> bids = bidRepository.findAll().stream()
                .filter(b -> Boolean.TRUE.equals(b.getIsWinner()) && "APPROVED".equalsIgnoreCase(b.getStatus()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(formatBids(bids));
    }

    /**
     * Helper method to format the response consistently for the Frontend
     */
    private List<Map<String, Object>> formatBids(List<Bid> bids) {
        return bids.stream().map(b -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", b.getId());
            map.put("monthNo", b.getMonthNo());
            map.put("memberName", b.getMembership().getUser().getFullName());
            map.put("planName", b.getChitPlan().getName());
            map.put("planId", b.getChitPlan().getId());
            map.put("bidAmount", b.getBidAmount());
            map.put("prizeAmount", b.getPrizeAmount());
            map.put("payoutDate", b.getPayoutDate());
            map.put("status", b.getStatus());
            map.put("bidDate", b.getBidDate());
            map.put("requestedAt", b.getBidDate());
            return map;
        }).collect(Collectors.toList());
    }
}