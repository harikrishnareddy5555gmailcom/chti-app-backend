package com.example.chitapp.util;

import com.example.chitapp.dto.PlanExportDto;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;

public class ExcelZipUtil {

    /* ================= PLAN SUMMARY ================= */
    public static byte[] generatePlanExcel(PlanExportDto dto) throws Exception {

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("Plan Summary");

        Row h = sheet.createRow(0);
        h.createCell(0).setCellValue("Plan Name");
        h.createCell(1).setCellValue("Plan Type");
        h.createCell(2).setCellValue("Status");
        h.createCell(3).setCellValue("Deleted");

        Row r = sheet.createRow(1);
        r.createCell(0).setCellValue(dto.getPlanName());
        r.createCell(1).setCellValue(dto.getPlanType());
        r.createCell(2).setCellValue(dto.getStatus());
        r.createCell(3).setCellValue(dto.isDeleted());

        return write(wb);
    }

    /* ================= MEMBERS ================= */
    public static byte[] generateMembersExcel(PlanExportDto dto) throws Exception {

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("Members");

        Row h = sheet.createRow(0);
        h.createCell(0).setCellValue("Name");
        h.createCell(1).setCellValue("Phone");
        h.createCell(2).setCellValue("Status");
        h.createCell(3).setCellValue("Has Lifted");
        h.createCell(4).setCellValue("Lifted Month");

        int row = 1;
        for (PlanExportDto.MemberRow m : dto.getMembers()) {
            Row r = sheet.createRow(row++);
            r.createCell(0).setCellValue(m.name());
            r.createCell(1).setCellValue(m.phone());
            r.createCell(2).setCellValue(m.status());
            r.createCell(3).setCellValue(m.hasLifted());
            r.createCell(4).setCellValue(
                    m.liftedMonth() != null ? m.liftedMonth() : 0
            );
        }

        return write(wb);
    }

    /* ================= INSTALLMENTS ================= */
    public static byte[] generateInstallmentsExcel(PlanExportDto dto) throws Exception {

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("Installments");

        Row h = sheet.createRow(0);
        h.createCell(0).setCellValue("Member");
        h.createCell(1).setCellValue("Month");
        h.createCell(2).setCellValue("Amount Due");
        h.createCell(3).setCellValue("Amount Paid");
        h.createCell(4).setCellValue("Status");
        h.createCell(5).setCellValue("Admin Notes");

        int row = 1;
        for (PlanExportDto.InstallmentRow i : dto.getInstallments()) {
            Row r = sheet.createRow(row++);
            r.createCell(0).setCellValue(i.memberName());
            r.createCell(1).setCellValue(i.monthNo());
            r.createCell(2).setCellValue(i.amountDue());
            r.createCell(3).setCellValue(i.amountPaid());
            r.createCell(4).setCellValue(i.status());
            r.createCell(5).setCellValue(i.adminNotes());
        }

        return write(wb);
    }

    /* ================= BIDS ================= */
    public static byte[] generateBidsExcel(PlanExportDto dto) throws Exception {

        Workbook wb = new XSSFWorkbook();
        Sheet sheet = wb.createSheet("Bids");

        Row h = sheet.createRow(0);
        h.createCell(0).setCellValue("Member");
        h.createCell(1).setCellValue("Month");
        h.createCell(2).setCellValue("Prize Amount");
        h.createCell(3).setCellValue("Status");

        int row = 1;
        for (PlanExportDto.BidRow b : dto.getBids()) {
            Row r = sheet.createRow(row++);
            r.createCell(0).setCellValue(b.memberName());
            r.createCell(1).setCellValue(b.monthNo());
            r.createCell(2).setCellValue(b.prizeAmount());
            r.createCell(3).setCellValue(b.status());
        }

        return write(wb);
    }

    /* ================= COMMON ================= */
    private static byte[] write(Workbook wb) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        wb.write(baos);
        wb.close();
        return baos.toByteArray();
    }
}
