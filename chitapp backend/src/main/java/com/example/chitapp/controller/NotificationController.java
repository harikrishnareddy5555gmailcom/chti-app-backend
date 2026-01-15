package com.example.chitapp.controller;

import com.example.chitapp.entity.NotificationConfig;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.NotificationConfigRepository;
import com.example.chitapp.repository.UserRepository;
import com.example.chitapp.service.NotificationSchedulerService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationSchedulerService schedulerService;
    private final NotificationConfigRepository configRepository;
    private final UserRepository userRepository;

    /* ============================================================
     * ✅ ADMIN NOTIFICATIONS
     * ============================================================ */

    @PostMapping("/admin/notifications/run")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> runNow() {
        schedulerService.dailyReminderJob();
        return ResponseEntity.ok(Map.of(
                "message", "Daily reminder job executed successfully"
        ));
    }

    // 📧 Send manual reminders to ALL pending users (overdue + upcoming range)
    @PostMapping("/admin/notifications/send/all")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendAll() {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();
        if (cfg.isEmpty() || Boolean.FALSE.equals(cfg.get().getManualSendEnabled())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Manual sending is disabled in config"
            ));
        }

        schedulerService.sendManualForAll();

        return ResponseEntity.ok(Map.of(
                "message", "Reminders sent to all pending users (overdue + upcoming range)"
        ));
    }

    // 📝 Send to ALL with custom message
    @PostMapping("/admin/notifications/send/all-with-note")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendAllWithNote(@RequestBody Map<String, String> body) {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();
        if (cfg.isEmpty() || Boolean.FALSE.equals(cfg.get().getManualSendEnabled())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Manual sending is disabled in config"
            ));
        }

        String msg = body.get("message");
        if (msg == null || msg.trim().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Message is required"
            ));
        }

        schedulerService.sendManualWithMessage(msg.trim());

        return ResponseEntity.ok(Map.of(
                "message", "Reminders sent with custom note to all pending users",
                "note", msg.trim()
        ));
    }

    // 📋 Send for specific PLAN
    @PostMapping("/admin/notifications/send/plan/{planId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendForPlan(@PathVariable Long planId) {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();
        if (cfg.isEmpty() || Boolean.FALSE.equals(cfg.get().getManualSendEnabled())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Manual sending is disabled in config"
            ));
        }

        schedulerService.sendManualForPlan(planId);

        return ResponseEntity.ok(Map.of(
                "message", "Reminders sent for plan",
                "planId", planId
        ));
    }

    // 👤 Send for specific Installment
    @PostMapping("/admin/notifications/send/member/{installmentId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> sendForMember(@PathVariable Long installmentId) {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();
        if (cfg.isEmpty() || Boolean.FALSE.equals(cfg.get().getManualSendEnabled())) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "Manual sending is disabled in config"
            ));
        }

        schedulerService.sendManualForMember(installmentId);

        return ResponseEntity.ok(Map.of(
                "message", "Reminder sent for specific installment/member",
                "installmentId", installmentId
        ));
    }

    /* ============================================================
     * ✅ CONFIGURATION (Admin Dashboard)
     * ============================================================ */

    @GetMapping("/admin/notifications/config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getConfig() {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();

        if (cfg.isPresent()) {
            return ResponseEntity.ok(cfg.get());
        }

        NotificationConfig defaultCfg = new NotificationConfig();
        defaultCfg.setDailyTime("08:00");
        defaultCfg.setDaysBefore(2);
        defaultCfg.setEmailEnabled(true);
        defaultCfg.setEmailSevenDay(true);
        defaultCfg.setEmailUpcoming(true);
        defaultCfg.setEmailOverdue(true);
        defaultCfg.setSmsEnabled(false);
        defaultCfg.setManualSendEnabled(true);
        defaultCfg.setUrgentNotifications(true);

        return ResponseEntity.ok(defaultCfg);
    }

    @PutMapping("/admin/notifications/config")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> updateConfig(@RequestBody NotificationConfig req) {
        Optional<NotificationConfig> cfgOpt = configRepository.findAll().stream().findFirst();
        NotificationConfig cfg = cfgOpt.orElse(new NotificationConfig());

        cfg.setDailyTime(req.getDailyTime() != null ? req.getDailyTime() : "08:00");
        cfg.setDaysBefore(req.getDaysBefore());
        cfg.setDailyForLast7Days(req.getDailyForLast7Days());

        // Email settings
        cfg.setEmailEnabled(req.getEmailEnabled() != null ? req.getEmailEnabled() : true);
        cfg.setEmailSevenDay(req.getEmailSevenDay() != null ? req.getEmailSevenDay() : true);
        cfg.setEmailUpcoming(req.getEmailUpcoming() != null ? req.getEmailUpcoming() : true);
        cfg.setEmailOverdue(req.getEmailOverdue() != null ? req.getEmailOverdue() : true);

        // SMS settings
        cfg.setSmsEnabled(req.getSmsEnabled() != null ? req.getSmsEnabled() : false);
        cfg.setSmsSevenDay(req.getSmsSevenDay());
        cfg.setSmsUpcoming(req.getSmsUpcoming());
        cfg.setSmsOverdue(req.getSmsOverdue());

        // Other settings
        cfg.setUrgentNotifications(req.getUrgentNotifications() != null ? req.getUrgentNotifications() : true);
        cfg.setManualSendEnabled(req.getManualSendEnabled() != null ? req.getManualSendEnabled() : true);

        configRepository.save(cfg);

        return ResponseEntity.ok(Map.of(
                "message", "Notification configuration updated successfully",
                "config", cfg,
                "nextRun", "Next scheduled run: " + cfg.getDailyTime()
        ));
    }

    @GetMapping("/admin/notifications/preview")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> preview() {
        return ResponseEntity.ok(schedulerService.getPreviewList());
    }

    @GetMapping("/admin/notifications/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getStats() {
        Optional<NotificationConfig> cfg = configRepository.findAll().stream().findFirst();

        Map<String, Object> stats = Map.of(
                "lastRunTime", cfg.map(NotificationConfig::getLastRunTime).orElse("Never"),
                "lastRunCount", cfg.map(NotificationConfig::getLastRunCount).orElse(0),
                "dailyTime", cfg.map(NotificationConfig::getDailyTime).orElse("08:00"),
                "daysBefore", cfg.map(NotificationConfig::getDaysBefore).orElse(2),
                "emailEnabled", cfg.map(NotificationConfig::getEmailEnabled).orElse(true),
                "smsEnabled", cfg.map(NotificationConfig::getSmsEnabled).orElse(false)
        );

        return ResponseEntity.ok(stats);
    }

    /* ============================================================
     * ✅ MEMBER NOTIFICATIONS (Token Based)
     * ============================================================ */

    @GetMapping("/member/notifications")
    @PreAuthorize("hasRole('MEMBER')")
    public ResponseEntity<?> getMyNotifications() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName(); // JWT subject

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));

        List<Map<String, Object>> alerts = schedulerService.getMemberAlerts(user.getId());

        return ResponseEntity.ok(Map.of(
                "notifications", alerts,
                "count", alerts.size()
        ));
    }

    /* ============================================================
     * ⚠️ OLD endpoint kept (debug only)
     * ============================================================ */
    @GetMapping("/admin/notifications/member/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<?> getMemberNotifications(@PathVariable Long userId) {
        List<Map<String, Object>> alerts = schedulerService.getMemberAlerts(userId);
        return ResponseEntity.ok(Map.of(
                "notifications", alerts,
                "count", alerts.size(),
                "debug_userId", userId
        ));
    }
}
