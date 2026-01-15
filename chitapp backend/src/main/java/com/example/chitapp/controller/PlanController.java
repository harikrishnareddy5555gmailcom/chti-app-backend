package com.example.chitapp.controller;

import com.example.chitapp.entity.ChitMembership;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.ChitMembershipRepository;
import com.example.chitapp.repository.ChitPlanRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin/chits")
public class PlanController {

    private final ChitPlanRepository planRepository;
    private final ChitMembershipRepository membershipRepository;

    public PlanController(ChitPlanRepository planRepository, ChitMembershipRepository membershipRepository) {
        this.planRepository = planRepository;
        this.membershipRepository = membershipRepository;
    }



    // ✅ UPDATED METHOD (STATUS LOGIC ADDED HERE)
    @GetMapping
    public ResponseEntity<?> list() {

        List<ChitPlan> plans = planRepository.findAll();
        List<Map<String, Object>> response = new ArrayList<>();

        for (ChitPlan plan : plans) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", plan.getId());
            map.put("name", plan.getName());
            map.put("totalMonths", plan.getTotalMonths());
            map.put("installmentAmount", plan.getBaseInstallment());
            map.put("startDate", plan.getStartDate());
            map.put("dueDay", plan.getDueDay());

            // 🔹 STATUS CALCULATION (IMPORTANT PART)
            if (plan.getStartDate() != null && plan.getStartDate().isAfter(LocalDate.now())) {
                map.put("status", "UPCOMING");
            } else if ("COMPLETED".equalsIgnoreCase(plan.getStatus())) {
                map.put("status", "COMPLETED");
            } else {
                map.put("status", "RUNNING");
            }

            response.add(map);
        }

        return ResponseEntity.ok(response);
    }

    // ⛔ UNCHANGED
    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreatePlanRequest req) {
        ChitPlan p = ChitPlan.builder()
                .name(req.getName())
                .totalMonths(req.getTotalMonths())
                .baseInstallment(req.getBaseInstallment())
                .startDate(req.getStartDate())
                .dueDay(req.getDueDay())
                .status(req.getStatus() != null ? req.getStatus() : "RUNNING")
                .build();

        ChitPlan saved = planRepository.save(p);
        return ResponseEntity.ok(saved);
    }

    // ⛔ UNCHANGED
    @GetMapping("/{id}")
    public ResponseEntity<?> get(@PathVariable Long id) {
        Optional<ChitPlan> p = planRepository.findById(id);
        return p.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }



    // ⛔ UNCHANGED DTO
    public static class CreatePlanRequest {
        private String name;
        private Integer totalMonths;
        private Double installmentAmount;
        private LocalDate startDate;
        private Integer dueDay;
        private String status;

        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Integer getTotalMonths() { return totalMonths; }
        public void setTotalMonths(Integer totalMonths) { this.totalMonths = totalMonths; }
        public Double getBaseInstallment() { return installmentAmount; }
        public void setInstallmentAmount(Double installmentAmount) { this.installmentAmount = installmentAmount; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public Integer getDueDay() { return dueDay; }
        public void setDueDay(Integer dueDay) { this.dueDay = dueDay; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }
}
