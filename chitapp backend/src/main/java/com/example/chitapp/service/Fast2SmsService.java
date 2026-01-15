package com.example.chitapp.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

@Service
@Primary
public class Fast2SmsService implements SmsService {

    private final RestTemplate restTemplate;
    private final String apiKey;
    private final String baseUrl;

    public Fast2SmsService(RestTemplate restTemplate,
                           @Value("${fast2sms.apiKey}") String apiKey,
                           @Value("${fast2sms.baseUrl}") String baseUrl) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
    }

    /**
     * Sends SMS using Fast2SMS simple V2 endpoint.
     * Note: Fast2SMS expects JSON body with keys like route, message, language, numbers, flash.
     */
    @Override
    public void sendSms(String toPhoneNumber, String message) {
        try {
            String url = baseUrl; // e.g., https://www.fast2sms.com/dev/bulkV2

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("authorization", apiKey);

            // Build JSON payload as Map
            Map<String, Object> payload = Map.of(
                    "route", "q",
                    "message", message,
                    "language", "english",
                    "numbers", toPhoneNumber
            );

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(payload, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, request, String.class);

            if (response.getStatusCode().value() == 200) {
                System.out.println("SMS sent successfully");
            } else {
                System.out.println("Failed to send SMS: " + response.getBody());
            }

        } catch (Exception ex) {
            System.err.println("Fast2Sms exception: " + ex.getMessage());
        }
    }
}
