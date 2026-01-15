package com.example.chitapp.controller;

import com.example.chitapp.entity.ChitAuction;
import com.example.chitapp.entity.Installment;
import com.example.chitapp.repository.ChitAuctionRepository;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.service.PdfService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/admin/reports")
@CrossOrigin(origins = "http://localhost:5173")
public class ReportController {

    @Autowired
    private InstallmentRepository installmentRepository;
    @Autowired private ChitAuctionRepository auctionRepository;
    @Autowired private PdfService pdfService;


    @GetMapping("/plan/{planId}/month/{monthNo}/pdf")
    public ResponseEntity<byte[]> downloadMonthlyPdf(
            @PathVariable Long planId,
            @PathVariable int monthNo) {

        List<Installment> installments = installmentRepository.findByPlanIdAndMonthNo(planId, monthNo);
        List<ChitAuction> winners = auctionRepository.findWinnersByChitPlanIdAndMonthNo(planId, monthNo);

        byte[] pdf = pdfService.generateMonthlyPlanReport(installments, winners, monthNo);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Report_Month_" + monthNo + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
    @GetMapping("/plan/{planId}/month/{monthNo}/excel")
    public ResponseEntity<byte[]> downloadMonthlyExcel(@PathVariable Long planId, @PathVariable int monthNo) {
        List<Installment> installments = installmentRepository.findByPlanIdAndMonthNo(planId, monthNo);
        List<ChitAuction> winners = auctionRepository.findByChitPlanIdAndMonthNo(planId, monthNo);

        byte[] excel = pdfService.generateMonthlyExcelReport(installments, winners, monthNo);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=Report_Month_" + monthNo + ".xlsx")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(excel);
    }

}