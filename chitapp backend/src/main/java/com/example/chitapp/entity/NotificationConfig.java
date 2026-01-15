package com.example.chitapp.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "notification_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationConfig {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne
    @JoinColumn(name = "chit_plan_id")
    private ChitPlan chitPlan;



    // 📅 TIME CONTROL - When to send daily reminders (default: 08:00 AM)
    private String dailyTime = "08:00";  // HH:mm format

    // 📊 REMINDER LOGIC - How many days before due date
    private Integer daysBefore = 2;      // Default: 2 days before

    // 🔄 DAILY REMINDERS - Toggle for last 7 days daily
    private Boolean dailyForLast7Days = false;

    // 📧 EMAIL SETTINGS
    private Boolean emailEnabled = true;     // Enable/disable all emails
    private Boolean emailSevenDay = true;    // 7 days before
    private Boolean emailUpcoming = true;    // Due soon (within daysBefore)
    private Boolean emailOverdue = true;     // Past due date

    // 📱 SMS SETTINGS (Future enable when you have SMS credits)
    private Boolean smsEnabled = false;      // Master SMS toggle
    private Boolean smsSevenDay = false;
    private Boolean smsUpcoming = false;
    private Boolean smsOverdue = false;

    // 🚨 URGENT NOTIFICATIONS (Member dashboard)
    private Boolean urgentNotifications = true;  // Show overdue on member dashboard

    // 📝 MANUAL SEND SETTINGS
    private Boolean manualSendEnabled = true;    // Allow /send/all endpoints

    // 📊 LAST RUN INFO (for admin dashboard)
    private String lastRunTime;
    private Integer lastRunCount;

}
