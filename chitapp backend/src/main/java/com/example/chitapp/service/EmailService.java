package com.example.chitapp.service;

import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private final JavaMailSender mailSender;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    // =====================================================
    // ✅ ASYNC: Simple Email (Forgot Password / Notifications)
    // =====================================================
    @Async
    public void sendSimpleMessage(String to, String subject, String text) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(text, false); // plain text

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("Simple Email Error: " + e.getMessage());
        }
    }

    // =====================================================
    // ✅ NEW: ASYNC HTML Email (No attachment) - for PARTIAL payments
    // =====================================================
    @Async
    public void sendHtmlMail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, false, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true); // html

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("HTML Email Error: " + e.getMessage());
        }
    }

    // =====================================================
    // ✅ BACKWARD COMPATIBILITY (DO NOT REMOVE)
    // =====================================================
    public void sendMailWithAttachment(
            String to,
            String subject,
            String body,
            byte[] attachment,
            String fileName
    ) {
        sendHtmlMailWithAttachment(to, subject, body, attachment, fileName);
    }

    // =====================================================
    // ✅ ASYNC: HTML Email with Attachment (Receipts, Lift Approval)
    // =====================================================
    @Async
    public void sendHtmlMailWithAttachment(
            String to,
            String subject,
            String htmlBody,
            byte[] attachment,
            String fileName
    ) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper =
                    new MimeMessageHelper(message, true, "UTF-8");

            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);

            if (attachment != null && fileName != null) {
                helper.addAttachment(fileName, new ByteArrayResource(attachment));
            }

            mailSender.send(message);
        } catch (Exception e) {
            System.err.println("Email Error: " + e.getMessage());
        }
    }
}
