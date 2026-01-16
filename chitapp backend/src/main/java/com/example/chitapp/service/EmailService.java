package com.example.chitapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class EmailService {

    private final WebClient webClient;

    @Value("${BREVO_API_KEY:}")
    private String brevoApiKey;

    @Value("${MAIL_FROM:}")
    private String mailFrom;

    @Value("${MAIL_FROM_NAME:Chit App}")
    private String mailFromName;

    public EmailService(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder
                .baseUrl("https://api.brevo.com/v3")
                .build();
    }

    // =====================================================
    // ✅ ASYNC: Simple Email (Forgot Password / Notifications)
    // =====================================================
    @Async
    public void sendSimpleMessage(String to, String subject, String text) {
        try {
            Map<String, Object> payload = buildBasePayload(to, subject);
            payload.put("textContent", text);

            sendBrevoRequest(payload);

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
            Map<String, Object> payload = buildBasePayload(to, subject);
            payload.put("htmlContent", htmlBody);

            sendBrevoRequest(payload);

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
            Map<String, Object> payload = buildBasePayload(to, subject);
            payload.put("htmlContent", htmlBody);

            if (attachment != null && fileName != null) {
                String base64 = Base64.getEncoder().encodeToString(attachment);

                Map<String, Object> attachmentObj = new HashMap<>();
                attachmentObj.put("name", fileName);
                attachmentObj.put("content", base64);

                payload.put("attachment", List.of(attachmentObj));
            }

            sendBrevoRequest(payload);

        } catch (Exception e) {
            System.err.println("Email Error: " + e.getMessage());
        }
    }

    // =====================================================
    // ✅ Helpers
    // =====================================================
    private Map<String, Object> buildBasePayload(String to, String subject) {
        if (brevoApiKey == null || brevoApiKey.isBlank()) {
            throw new RuntimeException("BREVO_API_KEY is missing in environment variables");
        }
        if (mailFrom == null || mailFrom.isBlank()) {
            throw new RuntimeException("MAIL_FROM is missing in environment variables");
        }

        Map<String, Object> payload = new HashMap<>();

        Map<String, Object> sender = new HashMap<>();
        sender.put("name", mailFromName);
        sender.put("email", mailFrom);

        payload.put("sender", sender);

        // ✅ replyTo (recommended)
        Map<String, Object> replyTo = new HashMap<>();
        replyTo.put("email", mailFrom);
        replyTo.put("name", mailFromName);
        payload.put("replyTo", replyTo);

        // ✅ receiver
        payload.put("to", List.of(Map.of("email", to)));

        payload.put("subject", subject);

        return payload;
    }

    private void sendBrevoRequest(Map<String, Object> payload) {
        try {
            String response = webClient.post()
                    .uri("/smtp/email")
                    .header("api-key", brevoApiKey)
                    .header("accept", "application/json")
                    .header("Content-Type", "application/json")
                    .bodyValue(payload)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();

            if (response != null) {
                System.out.println("Brevo Email Response: " + response);
            }
        } catch (Exception e) {
            System.err.println("Brevo API Error: " + e.getMessage());
            throw e;
        }
    }
}
