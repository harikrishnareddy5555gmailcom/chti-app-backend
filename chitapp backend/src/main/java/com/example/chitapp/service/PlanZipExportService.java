package com.example.chitapp.service;

import com.example.chitapp.dto.PlanExportDto;
import com.example.chitapp.entity.ChitPlan;
import com.example.chitapp.repository.ChitPlanRepository;
import com.example.chitapp.util.ExcelZipUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
@RequiredArgsConstructor
public class PlanZipExportService {

    private final PlanExportService planExportService;
    private final PdfService pdfService;
    private final ChitPlanRepository chitPlanRepository;

    public byte[] generatePlanZip(Long planId) throws Exception {

        ChitPlan plan = chitPlanRepository.findById(planId)
                .orElseThrow(() -> new RuntimeException("Plan not found"));

        // 🔐 MARK ZIP DOWNLOADED (AUDIT FLAG)
        plan.setZipDownloadedAt(LocalDateTime.now());
        chitPlanRepository.save(plan);

        PlanExportDto dto = planExportService.collectPlanData(planId);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ZipOutputStream zip = new ZipOutputStream(baos);

        zip.putNextEntry(new ZipEntry("plan-summary.pdf"));
        zip.write(pdfService.generatePlanReport(dto));
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry("plan-summary.xlsx"));
        zip.write(ExcelZipUtil.generatePlanExcel(dto));
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry("members/members.xlsx"));
        zip.write(ExcelZipUtil.generateMembersExcel(dto));
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry("installments/installments.xlsx"));
        zip.write(ExcelZipUtil.generateInstallmentsExcel(dto));
        zip.closeEntry();

        zip.putNextEntry(new ZipEntry("bids/bids.xlsx"));
        zip.write(ExcelZipUtil.generateBidsExcel(dto));
        zip.closeEntry();

        zip.finish();
        zip.close();

        return baos.toByteArray();
    }
}
