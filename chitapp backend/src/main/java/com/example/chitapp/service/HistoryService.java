package com.example.chitapp.service;

import com.example.chitapp.dto.HistoryResponseDto;
import com.example.chitapp.entity.Bid;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.BidRepository;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class HistoryService {

    @Autowired
    private InstallmentRepository installmentRepository;

    @Autowired
    private BidRepository bidRepository;

    @Autowired
    private UserRepository userRepository;

    public HistoryResponseDto getMemberHistory(String email) {
        var user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Full installment list (history)
        List<Installment> allInstallments = installmentRepository.findAllByUserId(user.getId());

        // Winning Bids (unchanged)
        List<Bid> winningBids = bidRepository.findWinningBidsByUserId(user.getId());

        // Total Paid: sum of amountPaid for PAID installments
        Double totalPaid = allInstallments.stream()
                .filter(i -> "PAID".equalsIgnoreCase(i.getPaymentStatus()))
                .mapToDouble(i -> i.getAmountPaid() != null ? i.getAmountPaid() : 0.0)
                .sum();

        // Total Lifted (unchanged logic)
        Double totalLifted = winningBids.stream()
                .mapToDouble(bid -> {
                    if (bid.getPrizeAmount() != null && bid.getPrizeAmount() > 0) {
                        return bid.getPrizeAmount();
                    }
                    ChitPlan plan = bid.getChitPlan();
                    double totalPlanValue = plan.getChitAmount();

                    if ("FIXED".equalsIgnoreCase(plan.getPlanType())) {
                        return totalPlanValue;
                    } else {
                        double bidAmt = bid.getBidAmount() != null ? bid.getBidAmount() : 0.0;
                        return totalPlanValue - bidAmt;
                    }
                })
                .sum();

        // ✅ IMPORTANT: Build lightweight payment list with notes + plan name
        List<Map<String, Object>> paymentDtos = allInstallments.stream().map(i -> {
            Map<String, Object> m = new HashMap<>();

            m.put("id", i.getId());
            m.put("monthNo", i.getMonthNo());
            m.put("paidDate", i.getPaidDate());
            m.put("amountPaid", i.getAmountPaid() != null ? i.getAmountPaid() : 0.0);
            m.put("paymentStatus", i.getPaymentStatus());

            // ✅ Notes
            m.put("adminNotes", i.getAdminNotes());
            m.put("requestNotes", i.getRequestNotes());

            // ✅ Keep your existing UI working (record.membership?.chitPlan?.name)
            Map<String, Object> plan = new HashMap<>();
            plan.put("name",
                    i.getMembership() != null && i.getMembership().getChitPlan() != null
                            ? i.getMembership().getChitPlan().getName()
                            : "General Plan"
            );

            Map<String, Object> membership = new HashMap<>();
            membership.put("chitPlan", plan);
            m.put("membership", membership);

            return m;
        }).collect(Collectors.toList());

        // ✅ return payments as DTO maps (not entities)
        return new HistoryResponseDto(paymentDtos, winningBids, totalPaid, totalLifted);
    }
}
