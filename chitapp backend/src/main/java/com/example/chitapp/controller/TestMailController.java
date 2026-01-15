//package com.example.chitapp.controller;
//
//import com.example.chitapp.service.EmailService;
//import org.springframework.web.bind.annotation.GetMapping;
//import org.springframework.web.bind.annotation.RestController;
//
//@RestController
//public class TestMailController {
//
//    private final EmailService emailService;
//
//    public TestMailController(EmailService emailService) {
//        this.emailService = emailService;
//    }
//
//    @GetMapping("/api/test/mail")
//    public String testMail() {
//        emailService.sendMail(
//                "YOUR_EMAIL@gmail.com",
//                "Chit App Test Mail",
//                "Mail system is working successfully."
//        );
//        return "Mail triggered";
//    }
//}
