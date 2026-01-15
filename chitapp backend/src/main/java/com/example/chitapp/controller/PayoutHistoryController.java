package com.example.chitapp.controller;

import com.example.chitapp.entity.User;
import com.example.chitapp.repository.PayoutRepository;
import com.example.chitapp.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class PayoutHistoryController {

    private final PayoutRepository payoutRepository;
    private final UserRepository userRepository;

    public PayoutHistoryController(PayoutRepository payoutRepository,
                                   UserRepository userRepository) {
        this.payoutRepository = payoutRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/member/payouts")
    public ResponseEntity<?> memberPayouts(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();
        return ResponseEntity.ok(payoutRepository.findByMemberId(user.getId()));
    }

    @GetMapping("/admin/payouts")
    public ResponseEntity<?> allPayouts() {
        return ResponseEntity.ok(payoutRepository.findAll());
    }
}
