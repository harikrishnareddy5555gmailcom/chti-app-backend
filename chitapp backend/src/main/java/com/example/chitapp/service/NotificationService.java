package com.example.chitapp.service;

import com.example.chitapp.entity.Bid;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.User;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final EmailService emailService;
    private final SmsService smsService;

    public NotificationService(EmailService emailService, SmsService smsService) {
        this.emailService = emailService;
        this.smsService = smsService;
    }

    @Async
    public void sendBidApprovedNotifications(Bid bid) {
        try {
            if (bid == null || bid.getMembership() == null || bid.getMembership().getUser() == null) return;

            User user = bid.getMembership().getUser();

            String planName = (bid.getChitPlan() != null) ? bid.getChitPlan().getName() : "Chit Plan";
            int monthNo = (bid.getMonthNo() != null) ? bid.getMonthNo() : 0;
            double prize = (bid.getPrizeAmount() != null) ? bid.getPrizeAmount() : 0.0;
            double bidAmount = (bid.getBidAmount() != null) ? bid.getBidAmount() : 0.0;

            emailService.sendSimpleMessage(
                    user.getEmail(),
                    "Chit Lift Approved",
                    "Dear " + safe(user.getFullName()) + ",\n\n" +
                            "Your chit lift has been approved.\n\n" +
                            "Plan: " + planName + "\n" +
                            "Month: " + monthNo + "\n" +
                            "Bid Amount: ₹" + String.format("%.2f", bidAmount) + "\n" +
                            "Prize Amount: ₹" + String.format("%.2f", prize) + "\n\n" +
                            "Regards,\nChit Team"
            );

            smsService.sendSms(
                    user.getPhone(),
                    "Chit approved! Plan: " + planName +
                            ", Month: " + monthNo +
                            ", Prize: ₹" + String.format("%.2f", prize)
            );

        } catch (Exception e) {
            System.err.println("Async Bid Notification failed: " + e.getMessage());
        }
    }

    /**
     * Old simple method (keep if used anywhere else).
     */
    @Async
    public void sendPaymentConfirmedNotifications(Installment ins) {
        try {
            if (ins == null || ins.getMembership() == null || ins.getMembership().getUser() == null) return;

            User user = ins.getMembership().getUser();
            String planName = ins.getMembership().getChitPlan() != null ? ins.getMembership().getChitPlan().getName() : "Chit Plan";
            Integer monthNo = ins.getMonthNo() != null ? ins.getMonthNo() : 0;
            Double paid = ins.getAmountPaid() != null ? ins.getAmountPaid() : 0.0;

            emailService.sendSimpleMessage(
                    user.getEmail(),
                    "Payment Confirmed",
                    "Dear " + safe(user.getFullName()) + ",\n\n" +
                            "Payment confirmed for " + planName + ".\n\n" +
                            "Month: " + monthNo + "\n" +
                            "Paid Amount: ₹" + String.format("%.2f", paid) + "\n\n" +
                            "Regards,\nChit Team"
            );

            smsService.sendSms(
                    user.getPhone(),
                    "Payment confirmed for Month " + monthNo +
                            ", Amount ₹" + String.format("%.2f", paid)
            );

        } catch (Exception e) {
            System.err.println("Async Payment Notification failed: " + e.getMessage());
        }
    }

    /**
     * Used by InstallmentController.adminMarkPaid() when installment becomes fully PAID (with PDF receipt).
     */
    @Async
    public void sendPaymentReceiptAsync(Installment ins, double paidNow, String txnId, byte[] pdf) {
        try {
            if (ins == null || ins.getMembership() == null || ins.getMembership().getUser() == null) return;

            User user = ins.getMembership().getUser();
            String planName = ins.getMembership().getChitPlan() != null ? ins.getMembership().getChitPlan().getName() : "Chit Plan";

            String emailBody = "<html><body>" +
                    "<h2>Payment Confirmed! ✅</h2>" +
                    "<p>Dear " + safe(user.getFullName()) + ",</p>" +
                    "<p>Your payment for <b>" + planName + "</b> has been verified.</p>" +
                    "<p><b>Amount:</b> ₹" + String.format("%.2f", paidNow) + "<br>" +
                    "<b>Transaction ID:</b> " + safe(txnId) + "</p>" +
                    "<p>Please find your receipt attached.</p>" +
                    "</body></html>";

            emailService.sendHtmlMailWithAttachment(
                    user.getEmail(),
                    "Payment Receipt - " + planName,
                    emailBody,
                    pdf,
                    "Receipt_Month_" + ins.getMonthNo() + ".pdf"
            );

            smsService.sendSms(
                    user.getPhone(),
                    "Payment confirmed! ₹" + String.format("%.2f", paidNow) +
                            " for Month " + ins.getMonthNo()
            );

        } catch (Exception e) {
            System.err.println("Async receipt notification failed: " + e.getMessage());
        }
    }

    /**
     * Used by InstallmentController.adminMarkPaid() when installment becomes PARTIAL (no PDF).
     */
    @Async
    public void sendPartialPaymentAsync(Installment ins,
                                        double paidNow,
                                        double newTotalPaid,
                                        double remaining,
                                        String adminNotes) {
        try {
            if (ins == null || ins.getMembership() == null || ins.getMembership().getUser() == null) return;

            User user = ins.getMembership().getUser();
            String planName = ins.getMembership().getChitPlan() != null ? ins.getMembership().getChitPlan().getName() : "Chit Plan";

            smsService.sendSms(
                    user.getPhone(),
                    "Partial payment received: ₹" + String.format("%.2f", paidNow) +
                            " for " + planName +
                            " (Month " + ins.getMonthNo() + "). Remaining: ₹" +
                            String.format("%.2f", remaining)
            );

            String safeAdminNotes = (adminNotes != null && !adminNotes.trim().isEmpty())
                    ? adminNotes.trim()
                    : "—";

            String emailBody = "<html><body>" +
                    "<h2>Partial Payment Received ✅</h2>" +
                    "<p>Dear " + safe(user.getFullName()) + ",</p>" +
                    "<p>Your partial payment has been recorded for <b>" + planName + "</b>.</p>" +
                    "<p><b>Month:</b> " + ins.getMonthNo() + "<br>" +
                    "<b>Paid now:</b> ₹" + String.format("%.2f", paidNow) + "<br>" +
                    "<b>Total paid:</b> ₹" + String.format("%.2f", newTotalPaid) + "<br>" +
                    "<b>Remaining:</b> ₹" + String.format("%.2f", remaining) + "</p>" +
                    "<p><b>Admin notes:</b> " + safeAdminNotes + "</p>" +
                    "</body></html>";

            emailService.sendHtmlMail(
                    user.getEmail(),
                    "Partial Payment Update - " + planName,
                    emailBody
            );

        } catch (Exception e) {
            System.err.println("Async partial notification failed: " + e.getMessage());
        }
    }

    private String safe(String s) {
        return s == null ? "" : s;
    }
}
