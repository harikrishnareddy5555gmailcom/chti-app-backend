package com.example.chitapp.service;

import com.example.chitapp.entity.Announcement;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.AnnouncementRepository;
import com.example.chitapp.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AnnouncementService {

    private final AnnouncementRepository announcementRepository;
    private final UserRepository userRepository;

    public AnnouncementService(AnnouncementRepository announcementRepository,
                               UserRepository userRepository) {
        this.announcementRepository = announcementRepository;
        this.userRepository = userRepository;
    }

    // ✅ Admin create announcement
    public Announcement createAnnouncement(Announcement announcement) {

        if (announcement.getTitle() == null || announcement.getTitle().trim().isEmpty()) {
            throw new RuntimeException("Title is required");
        }
        if (announcement.getMessage() == null || announcement.getMessage().trim().isEmpty()) {
            throw new RuntimeException("Message is required");
        }

        // ✅ ALWAYS SET ADMIN INFO FROM JWT
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            throw new RuntimeException("Unauthorized: Authentication missing");
        }

        String adminEmail = auth.getName(); // JWT sub = email
        User admin = userRepository.findByEmail(adminEmail)
                .orElseThrow(() -> new RuntimeException("Admin not found: " + adminEmail));

        // ✅ FIXED: SET NOT NULL DB FIELDS
        announcement.setCreatedByAdminId(admin.getId());
        announcement.setCreatedByAdminName(admin.getFullName() != null ? admin.getFullName() : admin.getEmail());

        // Default type
        if (announcement.getType() == null || announcement.getType().trim().isEmpty()) {
            announcement.setType("INFO");
        }

        // If not for all members, targetUserIds must be given
        if (!announcement.isForAllMembers()) {
            if (announcement.getTargetUserIds() == null || announcement.getTargetUserIds().isEmpty()) {
                throw new RuntimeException("Target members are required when forAllMembers=false");
            }

            // ✅ validate userIds exist
            List<Long> validUserIds = announcement.getTargetUserIds()
                    .stream()
                    .filter(id -> userRepository.existsById(id))
                    .distinct()
                    .collect(Collectors.toList());

            if (validUserIds.isEmpty()) {
                throw new RuntimeException("No valid target users found");
            }

            announcement.setTargetUserIds(validUserIds);
        } else {
            // for all members -> clear target list safely
            if (announcement.getTargetUserIds() != null) {
                announcement.getTargetUserIds().clear();
            }
        }

        // createdAt default
        if (announcement.getCreatedAt() == null) {
            announcement.setCreatedAt(LocalDateTime.now());
        }

        return announcementRepository.save(announcement);
    }

    // ✅ Member fetch announcements (all + targeted)
    public List<Announcement> getAnnouncementsForMember(Long userId) {
        List<Announcement> all = announcementRepository.findAll();

        return all.stream()
                .filter(a -> a.isForAllMembers()
                        || (a.getTargetUserIds() != null && a.getTargetUserIds().contains(userId)))
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
    }

    // ✅ Admin fetch all announcements
    public List<Announcement> getAllAnnouncements() {
        return announcementRepository.findAll()
                .stream()
                .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
                .collect(Collectors.toList());
    }

    // ✅ Admin delete announcement (Hard delete)
    public void deleteAnnouncement(Long announcementId) {
        if (!announcementRepository.existsById(announcementId)) {
            throw new RuntimeException("Announcement not found");
        }
        announcementRepository.deleteById(announcementId);
    }
}
