package com.example.chitapp.controller;

import com.example.chitapp.entity.Installment;
import com.example.chitapp.repository.InstallmentRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.PrintWriter;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/admin/reports")
public class ExportController {

    private final InstallmentRepository installmentRepository;

    public ExportController(InstallmentRepository installmentRepository) {
        this.installmentRepository = installmentRepository;
    }

    /**
     * Download CSV report of payments between dates
     *
     * Example:
     * GET /api/admin/reports/payments?from=2025-12-01&to=2025-12-31
     */
    @GetMapping(value = "/payments", produces = "text/csv")
    public ResponseEntity<byte[]> exportPaymentsToCsv(
            @RequestParam("from")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam("to")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to
    ) {

        List<Installment> installments =
                installmentRepository.findByPaidAtBetween(from, to);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(baos);

        // CSV Header
        writer.println("Member Name,Chit Plan,Installment No,Amount Paid,Transaction ID,Paid Date");

        for (Installment i : installments) {
            writer.printf(
                    "%s,%s,%d,%.2f,%s,%s%n",
                    i.getMembership().getUser().getFullName(),
                    i.getMembership().getChitPlan().getName(),
                    i.getMonthNo(),
                    i.getAmountPaid(),
                    i.getTransactionId(),
                    i.getPaidAt()
            );
        }

        writer.flush();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv"));
        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename("payments-report.csv")
                        .build()
        );

        return new ResponseEntity<>(baos.toByteArray(), headers, HttpStatus.OK);
    }
}
