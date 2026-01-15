//package com.example.chitapp.controller;
//
//import com.example.chitapp.service.MemberDeletionService;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//@RestController
//@RequestMapping("/api/admin/members")
//@RequiredArgsConstructor
//public class AdminMemberController {
//
//    private final MemberDeletionService memberDeletionService;
//
//    @DeleteMapping("/{userId}/hard-delete")
//    public ResponseEntity<?> hardDeleteMember(@PathVariable Long userId) {
//
//        memberDeletionService.hardDeleteMember(userId);
//        return ResponseEntity.ok("Member and all related data permanently deleted");
//    }
//}
