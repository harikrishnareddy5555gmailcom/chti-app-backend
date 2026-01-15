package com.example.chitapp.controller;

import com.example.chitapp.dto.PlanDeletionAnalysisDto;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.ChitPlanRepository;
import com.example.chitapp.service.PdfService;
import com.example.chitapp.service.PlanDeletionAnalysisService;
import com.example.chitapp.service.PlanDeletionService;
import com.example.chitapp.service.PlanExportService;
import com.example.chitapp.util.ExcelUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.chitapp.service.PlanZipExportService;



import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/plans")
@RequiredArgsConstructor
public class AdminPlanController {

    private final PlanExportService exportService;
    private final PdfService pdfService;
    private final ChitPlanRepository chitPlanRepository;
    private final PlanDeletionService planDeletionService;
    private final PlanDeletionAnalysisService analysisService;
    private final PlanZipExportService planZipExportService;


    // =============================
    // PLAN DELETE ANALYSIS (typed DTO)
    // =============================
    @GetMapping("/{planId}/delete-analysis")
    public ResponseEntity<PlanDeletionAnalysisDto> analyzeDelete(@PathVariable Long planId) {
        return ResponseEntity.ok(analysisService.analyze(planId));
    }

    // =============================
    // SOFT DELETE (WARN BUT ALLOW)
    // =============================
    @PostMapping("/{planId}/soft-delete")
    public ResponseEntity<?> softDeletePlan(@PathVariable Long planId) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        if (Boolean.TRUE.equals(plan.getDeleted())) {
            return ResponseEntity.badRequest().body("Plan already deleted");
        }

        var analysis = analysisService.analyze(planId);

        plan.setDeleted(true);
        plan.setDeletedAt(LocalDateTime.now());
        chitPlanRepository.save(plan);

        return ResponseEntity.ok(
                Map.of(
                        "message", "Plan soft deleted",
                        "warnings", analysis.getWarnings()
                )
        );
    }

    // =============================
    // RESTORE PLAN
    // =============================
    @PostMapping("/{planId}/restore")
    public ResponseEntity<?> restorePlan(@PathVariable Long planId) {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        if (!Boolean.TRUE.equals(plan.getDeleted())) {
            return ResponseEntity.badRequest().body("Plan is not deleted");
        }

        plan.setDeleted(false);
        plan.setDeletedAt(null);
        chitPlanRepository.save(plan);

        return ResponseEntity.ok("Plan restored successfully");
    }

    // =============================
    // HARD DELETE (DB CLEANUP + safety check)
    // =============================
    // NOTE: Keeping @DeleteMapping to match your current API contract.
    @DeleteMapping("/{planId}/hard-delete")
    public ResponseEntity<?> hardDeletePlan(@PathVariable Long planId) {

        var analysis = analysisService.analyze(planId);

        if (!analysis.isSafeToHardDelete()) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "error", "Plan must be soft deleted before hard delete",
                            "warnings", analysis.getWarnings()
                    )
            );
        }

        planDeletionService.hardDeletePlan(planId);

        return ResponseEntity.ok(
                Map.of(
                        "message", "Plan permanently deleted",
                        "warnings", analysis.getWarnings()
                )
        );
    }

    // =============================
    // VIEW ACTIVE / DELETED
    // =============================
    @GetMapping("/active")
    public ResponseEntity<?> getActivePlans() {
        return ResponseEntity.ok(chitPlanRepository.findByDeletedFalse());
    }

    @GetMapping("/deleted")
    public ResponseEntity<?> getDeletedPlans() {
        return ResponseEntity.ok(chitPlanRepository.findByDeletedTrue());
    }

    // =============================
    // EXPORTS
    // =============================
    @GetMapping("/{planId}/export/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable Long planId) throws Exception {
        var dto = exportService.collectPlanData(planId);
        byte[] pdf = pdfService.generatePlanReport(dto);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=plan.pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/{planId}/export/excel")
    public ResponseEntity<byte[]> exportExcel(@PathVariable Long planId) throws Exception {
        var dto = exportService.collectPlanData(planId);
        byte[] excel = ExcelUtil.generatePlanExcel(dto);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=plan.xlsx")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(excel);
    }
    @GetMapping("/{planId}/export/zip")
    public ResponseEntity<byte[]> exportZip(@PathVariable Long planId) throws Exception {

        byte[] zip = planZipExportService.generatePlanZip(planId); // ✅ CORRECT METHOD

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=plan.zip")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(zip);
    }


}
