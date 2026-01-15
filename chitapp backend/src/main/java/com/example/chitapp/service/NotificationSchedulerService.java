package com.example.chitapp.service;

import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.NotificationConfig;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.NotificationConfigRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class NotificationSchedulerService {

    private final InstallmentRepository installmentRepository;
    private final NotificationConfigRepository configRepository;
    private final SmsService smsService;
    private final EmailService emailService;

    public NotificationSchedulerService(
            InstallmentRepository installmentRepository,
            NotificationConfigRepository configRepository,
            SmsService smsService,
            EmailService emailService
    ) {
        this.installmentRepository = installmentRepository;
        this.configRepository = configRepository;
        this.smsService = smsService;
        this.emailService = emailService;
    }

    /* ============================================================
     * ✅ DAILY SCHEDULER JOB
     * ============================================================ */

    @Scheduled(cron = "${chit.notifications.cron:0 0 8 * * ?}")
    @Transactional
    public void dailyReminderJob() {
        System.out.println(">>> 📧 Daily Reminder JOB running at " + LocalDateTime.now());

        NotificationConfig cfg = configRepository.findAll().stream().findFirst().orElse(null);
        if (cfg == null) {
            System.out.println(">>> ❌ No config found - skipping");
            return;
        }

        if (Boolean.FALSE.equals(cfg.getEmailEnabled())) {
            System.out.println(">>> ❌ Emails disabled in config - skipping");
            return;
        }

        int daysBefore = cfg.getDaysBefore() == null ? 2 : cfg.getDaysBefore();
        LocalDate today = LocalDate.now();
        LocalDate upcomingLimit = today.plusDays(daysBefore);
        LocalDate sevenDay = today.plusDays(7);

        int sentCount = 0;

        // ✅ Avoid duplicates per installment per run
        Set<Long> processedInstallments = new HashSet<>();

        // 1) EXACT 7 DAY reminders (only dueDate == today+7)
        if (Boolean.TRUE.equals(cfg.getEmailSevenDay())) {
            List<Installment> list = installmentRepository
                    .findByDueDateBetweenAndPaymentStatus(sevenDay, sevenDay, "PENDING");

            for (Installment ins : list) {
                if (processedInstallments.add(ins.getId())) {
                    if (sendReminder(ins, true, false, false, null, cfg)) sentCount++;
                }
            }
        }

        // 2) UPCOMING (today .. upcomingLimit) EXCLUDING 7 day
        if (Boolean.TRUE.equals(cfg.getEmailUpcoming())) {
            List<Installment> list = installmentRepository
                    .findByDueDateBetweenAndPaymentStatus(today, upcomingLimit, "PENDING");

            for (Installment ins : list) {
                if (ins.getDueDate() != null && ins.getDueDate().isEqual(sevenDay)) continue;

                if (processedInstallments.add(ins.getId())) {
                    if (sendReminder(ins, false, true, false, null, cfg)) sentCount++;
                }
            }
        }

        // 3) OVERDUE (dueDate < today)
        if (Boolean.TRUE.equals(cfg.getEmailOverdue())) {
            List<Installment> list = installmentRepository
                    .findByDueDateBeforeAndPaymentStatus(today, "PENDING");

            for (Installment ins : list) {
                if (processedInstallments.add(ins.getId())) {
                    if (sendReminder(ins, false, false, true, null, cfg)) sentCount++;
                }
            }
        }

        // stats
        cfg.setLastRunTime(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        cfg.setLastRunCount(sentCount);
        configRepository.save(cfg);

        System.out.println(">>> ✅ Reminder JOB finished - Sent: " + sentCount);
    }

    /* ============================================================
     * ✅ CENTRAL SEND METHOD
     * ============================================================ */

    private boolean sendReminder(
            Installment ins,
            boolean isSevenDay,
            boolean isBeforeDue,
            boolean isOverdue,
            String extraNote,
            NotificationConfig cfg
    ) {
        try {
            if (ins == null || ins.getMembership() == null || ins.getMembership().getUser() == null) return false;

            User user = ins.getMembership().getUser();
            String plan = ins.getMembership().getChitPlan() != null ? ins.getMembership().getChitPlan().getName() : "Chit Plan";
            LocalDate due = ins.getDueDate();

            String noteBlock = (extraNote != null && !extraNote.trim().isEmpty())
                    ? "\n\n📝 Note from Admin:\n" + extraNote.trim()
                    : "";

            // ✅ Email
            if (isSevenDay && Boolean.TRUE.equals(cfg.getEmailSevenDay())) {
                emailService.sendSimpleMessage(
                        user.getEmail(),
                        "📅 Chit Installment Due in 7 Days",
                        String.format(
                                "Dear %s,\n\nYour chit installment is due in 7 days.\n\n" +
                                        "📋 Plan: %s\n💰 Amount: ₹%.2f\n📅 Due Date: %s%s\n\n" +
                                        "Thank you,\nChit Management Team",
                                user.getFullName(), plan, ins.getAmountDue(), due, noteBlock
                        )
                );
            }

            if (isBeforeDue && Boolean.TRUE.equals(cfg.getEmailUpcoming())) {
                emailService.sendSimpleMessage(
                        user.getEmail(),
                        "📌 Chit Installment Due Soon",
                        String.format(
                                "Dear %s,\n\nYour chit installment is due soon.\n\n" +
                                        "📋 Plan: %s\n💰 Amount: ₹%.2f\n📅 Due Date: %s%s\n\n" +
                                        "Regards,\nChit Management Team",
                                user.getFullName(), plan, ins.getAmountDue(), due, noteBlock
                        )
                );
            }

            if (isOverdue && Boolean.TRUE.equals(cfg.getEmailOverdue())) {
                long days = (due != null) ? (LocalDate.now().toEpochDay() - due.toEpochDay()) : 0;

                emailService.sendSimpleMessage(
                        user.getEmail(),
                        "⚠️ OVERDUE Chit Installment",
                        String.format(
                                "Dear %s,\n\n⚠️ Your installment is OVERDUE by %d day(s).\n\n" +
                                        "📋 Plan: %s\n💰 Amount: ₹%.2f\n📅 Due Date: %s%s\n\n" +
                                        "If already paid, please ignore.\n\nThanks,\nChit Management Team",
                                user.getFullName(), days, plan, ins.getAmountDue(), due, noteBlock
                        )
                );
            }

            // ✅ SMS future support
            if (Boolean.TRUE.equals(cfg.getSmsEnabled())) {
                String smsMsg = isSevenDay ? "Chit installment due in 7 days"
                        : isBeforeDue ? "Chit installment due soon"
                        : "OVERDUE chit installment - pay now";
                safeSms(user, smsMsg);
            }

            return true;
        } catch (Exception e) {
            System.err.println("❌ Failed to send reminder for installment " + (ins != null ? ins.getId() : null) + ": " + e.getMessage());
            return false;
        }
    }

    private void safeSms(User user, String msg) {
        try {
            if (user == null || user.getPhone() == null) return;
            smsService.sendSms(user.getPhone(), msg);
        } catch (Exception ignored) {
        }
    }

    /* ============================================================
     * ✅ ADMIN MANUAL SEND
     * ============================================================ */

    public void sendManualForMember(Long installmentId) {
        checkManualEnabled();
        Installment ins = installmentRepository.findById(installmentId)
                .orElseThrow(() -> new RuntimeException("Installment not found"));

        NotificationConfig cfg = getConfig();

        // Send as UPCOMING or OVERDUE (not all 3)
        LocalDate today = LocalDate.now();
        boolean overdue = ins.getDueDate() != null && ins.getDueDate().isBefore(today);
        boolean dueSoon = !overdue;

        sendReminder(ins, false, dueSoon, overdue, null, cfg);
    }

    public void sendManualForPlan(Long planId) {
        checkManualEnabled();
        NotificationConfig cfg = getConfig();

        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(15); // ✅ do not send too far

        List<Installment> list = installmentRepository
                .findByMembership_ChitPlanIdAndPaymentStatus(planId, "PENDING")
                .stream()
                .filter(i -> i.getDueDate() != null && !i.getDueDate().isAfter(limit))
                .toList();

        for (Installment ins : list) {
            boolean overdue = ins.getDueDate().isBefore(today);
            boolean upcoming = !overdue;
            sendReminder(ins, false, upcoming, overdue, null, cfg);
        }
    }

    public void sendManualForAll() {
        checkManualEnabled();
        NotificationConfig cfg = getConfig();

        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(15); // ✅ do not send too far

        List<Installment> list = installmentRepository.findByPaymentStatus("PENDING")
                .stream()
                .filter(i -> i.getDueDate() != null && !i.getDueDate().isAfter(limit))
                .toList();

        for (Installment ins : list) {
            boolean overdue = ins.getDueDate().isBefore(today);
            boolean upcoming = !overdue;
            sendReminder(ins, false, upcoming, overdue, null, cfg);
        }
    }

    public void sendManualWithMessage(String message) {
        checkManualEnabled();
        NotificationConfig cfg = getConfig();

        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(15);

        List<Installment> targets = installmentRepository.findByPaymentStatus("PENDING")
                .stream()
                .filter(i -> i.getDueDate() != null && !i.getDueDate().isAfter(limit))
                .toList();

        for (Installment ins : targets) {
            boolean overdue = ins.getDueDate().isBefore(today);
            boolean upcoming = !overdue;
            sendReminder(ins, false, upcoming, overdue, message, cfg);
        }
    }

    /* ============================================================
     * ✅ CONFIG HELPERS
     * ============================================================ */

    private void checkManualEnabled() {
        NotificationConfig cfg = getConfig();
        if (Boolean.FALSE.equals(cfg.getManualSendEnabled())) {
            throw new RuntimeException("Manual sending disabled in config");
        }
    }

    private NotificationConfig getConfig() {
        return configRepository.findAll().stream().findFirst()
                .orElseGet(() -> {
                    NotificationConfig cfg = new NotificationConfig();
                    cfg.setEmailEnabled(true);
                    cfg.setEmailSevenDay(true);
                    cfg.setEmailUpcoming(true);
                    cfg.setEmailOverdue(true);
                    cfg.setSmsEnabled(false);
                    cfg.setManualSendEnabled(true);
                    cfg.setUrgentNotifications(true);
                    return cfg;
                });
    }

    /* ============================================================
     * ✅ PREVIEW FOR ADMIN UI
     * ============================================================ */

    public List<Map<String, Object>> getPreviewList() {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(15);

        return installmentRepository.findByPaymentStatus("PENDING")
                .stream()
                .filter(i -> i.getDueDate() != null && !i.getDueDate().isAfter(limit))
                .map(i -> {
                    Map<String, Object> m = new HashMap<>();
                    m.put("installmentId", i.getId());
                    m.put("memberName", i.getMembership().getUser().getFullName());
                    m.put("planName", i.getMembership().getChitPlan().getName());
                    m.put("dueDate", i.getDueDate());
                    m.put("amount", i.getAmountDue());

                    if (i.getDueDate().isBefore(today)) m.put("status", "OVERDUE");
                    else if (i.getDueDate().equals(today)) m.put("status", "DUE_TODAY");
                    else m.put("status", "UPCOMING");

                    return m;
                })
                .sorted((a, b) -> {
                    // sort overdue first, then due today, then upcoming
                    String sa = (String) a.get("status");
                    String sb = (String) b.get("status");
                    int pa = statusPriority(sa);
                    int pb = statusPriority(sb);

                    if (pa != pb) return Integer.compare(pa, pb);

                    LocalDate da = (LocalDate) a.get("dueDate");
                    LocalDate db = (LocalDate) b.get("dueDate");
                    return da.compareTo(db);
                })
                .toList();
    }

    /* ============================================================
     * ✅ MEMBER DASHBOARD ALERTS
     * ============================================================ */

    public List<Map<String, Object>> getMemberAlerts(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate limit = today.plusDays(7);

        return installmentRepository.findByMembership_UserIdAndPaymentStatus(userId, "PENDING")
                .stream()
                .filter(i -> i.getDueDate() != null && !i.getDueDate().isAfter(limit))
                .map(i -> {
                    Map<String, Object> alert = new HashMap<>();
                    alert.put("installmentId", i.getId());
                    alert.put("planName", i.getMembership().getChitPlan().getName());
                    alert.put("amount", i.getAmountDue());
                    alert.put("dueDate", i.getDueDate());

                    if (i.getDueDate().isBefore(today)) {
                        alert.put("type", "OVERDUE");
                        alert.put("daysOverdue", (int) (today.toEpochDay() - i.getDueDate().toEpochDay()));
                    } else if (i.getDueDate().equals(today)) {
                        alert.put("type", "DUE_TODAY");
                    } else {
                        alert.put("type", "UPCOMING");
                        alert.put("daysUntil", (int) (i.getDueDate().toEpochDay() - today.toEpochDay()));
                    }

                    return alert;
                })
                .sorted((a, b) -> {
                    String typeA = (String) a.get("type");
                    String typeB = (String) b.get("type");

                    int pa = alertPriority(typeA);
                    int pb = alertPriority(typeB);

                    if (pa != pb) return Integer.compare(pa, pb);

                    LocalDate da = (LocalDate) a.get("dueDate");
                    LocalDate db = (LocalDate) b.get("dueDate");
                    return da.compareTo(db);
                })
                .toList();
    }

    private int alertPriority(String type) {
        if ("OVERDUE".equals(type)) return 1;
        if ("DUE_TODAY".equals(type)) return 2;
        return 3;
    }

    private int statusPriority(String status) {
        if ("OVERDUE".equals(status)) return 1;
        if ("DUE_TODAY".equals(status)) return 2;
        return 3;
    }
}
