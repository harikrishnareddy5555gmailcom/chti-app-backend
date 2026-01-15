package com.example.chitapp.service;

import com.example.chitapp.entity.*;
import com.example.chitapp.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AuctionService {

    private final ChitAuctionRepository auctionRepository;
    private final ChitMembershipRepository membershipRepository;
    private final InstallmentRepository installmentRepository;
    private final PdfService pdfService;
    private final InstallmentGeneratorService installmentGeneratorService;
    private final PlanFlowFactory planFlowFactory;
    private final EmailService emailService;

    public AuctionService(
            ChitAuctionRepository auctionRepository,
            ChitMembershipRepository membershipRepository,
            InstallmentRepository installmentRepository,
            PdfService pdfService,
            InstallmentGeneratorService installmentGeneratorService,
            PlanFlowFactory planFlowFactory,
            EmailService emailService
    ) {
        this.auctionRepository = auctionRepository;
        this.membershipRepository = membershipRepository;
        this.installmentRepository = installmentRepository;
        this.pdfService = pdfService;
        this.installmentGeneratorService = installmentGeneratorService;
        this.planFlowFactory = planFlowFactory;
        this.emailService = emailService;
    }

    @Transactional
    public String finalizeWinner(Long auctionId) {

        ChitAuction winnerBid = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new RuntimeException("Auction not found"));

        ChitPlan plan = winnerBid.getChitPlan();
        int month = winnerBid.getMonthNo();
        User winnerUser = winnerBid.getUser();

        // 1️⃣ Mark this bid as WON
        winnerBid.setStatus("WON");
        auctionRepository.save(winnerBid);

        // 2️⃣ Reject all other bids for that month
        List<ChitAuction> otherBids =
                auctionRepository.findByChitPlanIdAndMonthNo(plan.getId(), month);

        for (ChitAuction bid : otherBids) {
            if (!bid.getId().equals(auctionId)) {
                bid.setStatus("REJECTED");
                auctionRepository.save(bid);
            }
        }

        // 3️⃣ Find membership
        ChitMembership winnerMembership =
                membershipRepository.findByChitPlanIdAndUserId(plan.getId(), winnerUser.getId())
                        .orElseThrow(() -> new RuntimeException("Membership not found for winner"));

        // 4️⃣ Handle lift logic (installments update etc.)
        PlanFlowService flow = planFlowFactory.getFlow(plan);
        flow.handleWinnerOrLift(winnerMembership, month);

        // 5️⃣ Calculate winning / lift amount
        double winningAmount = 0.0;

        if ("FIXED".equalsIgnoreCase(plan.getPlanType()) && plan.getFixedBidChart() != null) {

            // Example value: "1:22500,2:23000,3:23500"
            String chart = plan.getFixedBidChart();

            try {
                String[] entries = chart.split(",");
                for (String entry : entries) {
                    String[] kv = entry.split(":");
                    int m = Integer.parseInt(kv[0].trim());
                    double amt = Double.parseDouble(kv[1].trim());

                    if (m == month) {
                        winningAmount = amt;
                        break;
                    }
                }
            } catch (Exception e) {
                System.out.println("Error parsing fixed bid chart: " + chart);
            }

        } else {
            winningAmount = winnerBid.getBidAmount() != null ? winnerBid.getBidAmount() : 0.0;
        }


        // 6️⃣ Find updated installment amount after lift
        Double updatedInstallment =
                winnerMembership.getCurrentMonthlyInstallment() != null
                        ? winnerMembership.getCurrentMonthlyInstallment()
                        : plan.getPostLiftInstallment();

        // 7️⃣ 🎉 SEND EMAIL TO WINNER
        emailService.sendSimpleMessage(
                winnerUser.getEmail(),
                "🎉 Congratulations — Chit Amount Lifted",
                String.format(
                        "Dear %s,\n\n"
                                + "Congratulations! You have successfully lifted the chit amount for this month.\n\n"
                                + "Plan : %s\n"
                                + "Month : %d\n"
                                + "Lifted Amount : ₹%.2f\n"
                                + "Next Installment Amount : ₹%.2f\n\n"
                                + "Our team will contact you shortly for disbursement details.\n"
                                + "Please continue making your future installments on time.\n\n"
                                + "Warm regards,\n"
                                + "Chit Management Team",
                        winnerUser.getFullName(),
                        plan.getName(),
                        month,
                        winningAmount,
                        updatedInstallment == null ? 0.0 : updatedInstallment
                )
        );

        return "Winner finalized: " + winnerUser.getFullName();
    }

    public byte[] getAuctionReport(Long auctionId) {
        ChitAuction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new RuntimeException("Auction record not found"));

        List<ChitMembership> members =
                membershipRepository.findByChitPlanIdAndStatus(
                        auction.getChitPlan().getId(), "ACTIVE");

        double totalDiscount = auction.getBidAmount();
        double dividend = totalDiscount / (members.isEmpty() ? 1 : members.size());

        return pdfService.generateAuctionReport(auction, members, dividend);
    }
}
