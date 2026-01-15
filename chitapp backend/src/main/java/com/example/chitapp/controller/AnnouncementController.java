package com.example.chitapp.controller;

import com.example.chitapp.entity.Announcement;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.UserRepository;
import com.example.chitapp.service.AnnouncementService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
public class AnnouncementController {

    private final AnnouncementService announcementService;
    private final UserRepository userRepository;

    public AnnouncementController(AnnouncementService announcementService,
                                  UserRepository userRepository) {
        this.announcementService = announcementService;
        this.userRepository = userRepository;
    }

    // ✅ Admin: Create announcement
    @PostMapping("/admin/announcements")
    public ResponseEntity<?> createAnnouncement(@RequestBody Announcement announcement) {

        // ✅ get logged in admin from JWT
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName(); // JWT subject

        User admin = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Admin not found: " + email));

        // ✅ Ensure only ADMIN can create
        if (admin.getRole() != User.Role.ADMIN) {
            return ResponseEntity.status(403).body(Map.of(
                    "error", "Only admin can create announcements"
            ));
        }

        // ✅ IMPORTANT: set created by details here (do NOT trust frontend)
        announcement.setCreatedByAdminId(admin.getId());
        announcement.setCreatedByAdminName(admin.getFullName()); // show only name (not email)

        Announcement saved = announcementService.createAnnouncement(announcement);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Announcement created successfully");
        response.put("announcement", saved);
        return ResponseEntity.ok(response);
    }

    // ✅ Admin: Get all announcements
    @GetMapping("/admin/announcements")
    public ResponseEntity<?> getAllAnnouncements() {
        List<Announcement> list = announcementService.getAllAnnouncements();

        Map<String, Object> response = new HashMap<>();
        response.put("announcements", list);
        response.put("count", list.size());
        return ResponseEntity.ok(response);
    }

    // ✅ Admin: Hard delete announcement
    @DeleteMapping("/admin/announcements/{id}")
    public ResponseEntity<?> deleteAnnouncement(@PathVariable Long id) {
        announcementService.deleteAnnouncement(id);

        Map<String, Object> response = new HashMap<>();
        response.put("message", "Announcement deleted successfully");
        return ResponseEntity.ok(response);
    }

    // ✅ Member: Get announcements for logged-in member (NO userId needed)
    @GetMapping("/member/announcements")
    public ResponseEntity<?> getAnnouncementsForLoggedInMember() {

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found: " + email));

        List<Announcement> list = announcementService.getAnnouncementsForMember(user.getId());

        Map<String, Object> response = new HashMap<>();
        response.put("announcements", list);
        response.put("count", list.size());
        response.put("memberEmail", email);
        return ResponseEntity.ok(response);
    }

    // ✅ Old endpoint kept for safety (optional)
    @GetMapping("/member/announcements/{userId}")
    public ResponseEntity<?> getAnnouncementsForMember(@PathVariable Long userId) {

        List<Announcement> list = announcementService.getAnnouncementsForMember(userId);

        Map<String, Object> response = new HashMap<>();
        response.put("announcements", list);
        response.put("count", list.size());
        response.put("userId", userId);
        return ResponseEntity.ok(response);
    }
}
