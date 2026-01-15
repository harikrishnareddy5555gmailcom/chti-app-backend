package com.example.chitapp.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "announcements")
public class Announcement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Title like: "Happy Sankranti 🎉" / "New Plan Started"
    @Column(nullable = false, length = 150)
    private String title;

    // Main message content
    @Column(nullable = false, length = 2000)
    private String message;

    // Optional type
    // FESTIVAL | NEW_PLAN | INFO | ALERT
    @Column(nullable = false, length = 30)
    private String type = "INFO";

    // If true -> show to all members
    @Column(nullable = false)
    private boolean forAllMembers = true;

    // If forAllMembers=false -> selected userIds will be stored here
    @ElementCollection
    @CollectionTable(
            name = "announcement_target_users",
            joinColumns = @JoinColumn(name = "announcement_id")
    )
    @Column(name = "user_id")
    private List<Long> targetUserIds = new ArrayList<>();

    // Admin who created this announcement
    @Column(nullable = false)
    private Long createdByAdminId;

    @Column(nullable = false, length = 100)
    private String createdByAdminName;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // ---------------- Constructors ----------------
    public Announcement() {
    }

    // ---------------- Getters & Setters ----------------
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public boolean isForAllMembers() {
        return forAllMembers;
    }

    public void setForAllMembers(boolean forAllMembers) {
        this.forAllMembers = forAllMembers;
    }

    public List<Long> getTargetUserIds() {
        return targetUserIds;
    }

    public void setTargetUserIds(List<Long> targetUserIds) {
        this.targetUserIds = targetUserIds;
    }

    public Long getCreatedByAdminId() {
        return createdByAdminId;
    }

    public void setCreatedByAdminId(Long createdByAdminId) {
        this.createdByAdminId = createdByAdminId;
    }

    public String getCreatedByAdminName() {
        return createdByAdminName;
    }

    public void setCreatedByAdminName(String createdByAdminName) {
        this.createdByAdminName = createdByAdminName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
