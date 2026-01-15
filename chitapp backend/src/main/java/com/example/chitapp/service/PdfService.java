package com.example.chitapp.service;

import com.example.chitapp.dto.PlanExportDto;
import com.example.chitapp.entity.ChitAuction;
import com.example.chitapp.entity.ChitMembership;
import com.example.chitapp.entity.Installment;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.util.List;

@Service
public class PdfService {

    // ========================= PDF SECTION =========================

    /**
     * Professional Individual Payment Receipt with Account Stats
     */
    public byte[] generatePaymentReceipt(Installment ins, long paidMonths, long totalMonths, double totalPaid, double totalPending) {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, outputStream);
            document.open();

            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLUE);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.BLACK);

            Paragraph header = new Paragraph("CHIT FUND PAYMENT RECEIPT", headerFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);

            addTableCell(table, "Transaction ID:", ins.getTransactionId() != null ? ins.getTransactionId() : "N/A");
            addTableCell(table, "Member Name:", ins.getMembership().getUser().getFullName());
            addTableCell(table, "Plan Name:", ins.getMembership().getChitPlan().getName());
            addTableCell(table, "Month Number:", String.valueOf(ins.getMonthNo()));
            addTableCell(table, "Amount Paid:", "INR " + String.format("%.2f", ins.getAmountPaid()));
            addTableCell(table, "Date:", ins.getPaidDate() != null ? ins.getPaidDate().toString() : LocalDate.now().toString());

            document.add(table);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("ACCOUNT SUMMARY", boldFont));
            document.add(new Paragraph("----------------------------------------------------------"));
            document.add(new Paragraph("Installments Paid: " + paidMonths + " / " + totalMonths));
            document.add(new Paragraph("Total Paid till Date: INR " + String.format("%.2f", totalPaid)));
            document.add(new Paragraph("Total Pending Dues: INR " + String.format("%.2f", totalPending)));

            document.close();
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }

    /**
     * Updated Report Method for Admin Dashboard (PDF)
     * Now includes a highlighted Winner Section.
     */
    /**
     * Updated Report Method for Admin Dashboard (PDF)
     */
    public byte[] generateMonthlyPlanReport(List<Installment> installments, List<ChitAuction> winners, int monthNo) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4.rotate());
            PdfWriter.getInstance(document, out);
            document.open();

            // 1. Header
            Font headFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16, Color.DARK_GRAY);
            document.add(new Paragraph("MONTHLY SETTLEMENT REPORT - MONTH " + monthNo, headFont));
            document.add(new Paragraph("Report Date: " + LocalDate.now()));
            document.add(new Paragraph(" "));

            // 2. Highlighted Auction Winner Box
            if (winners != null && !winners.isEmpty()) {
                Font winnerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.WHITE);
                PdfPTable winTable = new PdfPTable(1);
                winTable.setWidthPercentage(100);

                for (ChitAuction w : winners) {
                    PdfPCell cell = new PdfPCell(new Phrase("🏆 AUCTION WINNER: " + w.getUser().getFullName().toUpperCase() +
                            " | WINNING BID: INR " + String.format("%.2f", w.getBidAmount()), winnerFont));
                    cell.setBackgroundColor(new Color(34, 139, 34)); // Success Green
                    cell.setPadding(10);
                    cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                    winTable.addCell(cell);
                }
                document.add(winTable);
            } else {
                // FIXED LINE BELOW: Used Font.ITALIC instead of FontFactory.HELVETICA_ITALIC
                Paragraph noWinner = new Paragraph("AUCTION WINNER: No winner finalized for this month.",
                        FontFactory.getFont(FontFactory.HELVETICA, 11, Font.ITALIC, Color.RED));
                document.add(noWinner);
            }
            document.add(new Paragraph(" "));

            // 3. Installments Table
            PdfPTable table = new PdfPTable(5);
            table.setWidthPercentage(100);
            addTableHeader(table, "Member Name", "Status", "Due Amount", "Paid Amount", "Transaction ID");

            for (Installment ins : installments) {
                table.addCell(ins.getMembership().getUser().getFullName());

                PdfPCell statusCell = new PdfPCell(new Phrase(ins.getPaymentStatus()));
                if ("PAID".equalsIgnoreCase(ins.getPaymentStatus())) statusCell.setBackgroundColor(new Color(220, 255, 220));
                table.addCell(statusCell);

                table.addCell("INR " + String.format("%.2f", ins.getAmountDue()));
                table.addCell("INR " + (ins.getAmountPaid() != null ? String.format("%.2f", ins.getAmountPaid()) : "0.00"));
                table.addCell(ins.getTransactionId() != null ? ins.getTransactionId() : "-");
            }

            document.add(table);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error: " + e.getMessage());
        }
    }
    // ========================= EXCEL SECTION =========================

    /**
     * Monthly Settlement Report (EXCEL)
     */
    public byte[] generateMonthlyExcelReport(List<Installment> installments, List<ChitAuction> winners, int monthNo) {
        try (org.apache.poi.ss.usermodel.Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            org.apache.poi.ss.usermodel.Sheet sheet = workbook.createSheet("Monthly Report Month " + monthNo);

            // Header Style
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_CORNFLOWER_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            int rowIdx = 0;

            // Report Header
            org.apache.poi.ss.usermodel.Row titleRow = sheet.createRow(rowIdx++);
            titleRow.createCell(0).setCellValue("MONTHLY SETTLEMENT REPORT - MONTH " + monthNo);

            // Winners Info in Excel
            if (winners != null && !winners.isEmpty()) {
                rowIdx++;
                org.apache.poi.ss.usermodel.Row winTitle = sheet.createRow(rowIdx++);
                winTitle.createCell(0).setCellValue("AUCTION WINNERS:");

                for (ChitAuction w : winners) {
                    org.apache.poi.ss.usermodel.Row r = sheet.createRow(rowIdx++);
                    r.createCell(0).setCellValue("WINNER: " + w.getUser().getFullName() + " | BID: " + w.getBidAmount());
                }
            }
            rowIdx++;

            // Data Table Header
            String[] cols = {"Member Name", "Status", "Due", "Paid", "Transaction ID"};
            org.apache.poi.ss.usermodel.Row hRow = sheet.createRow(rowIdx++);
            for (int i = 0; i < cols.length; i++) {
                org.apache.poi.ss.usermodel.Cell cell = hRow.createCell(i);
                cell.setCellValue(cols[i]);
                cell.setCellStyle(headerStyle);
            }

            // Data Rows
            for (Installment ins : installments) {
                org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(ins.getMembership().getUser().getFullName());
                row.createCell(1).setCellValue(ins.getPaymentStatus());
                row.createCell(2).setCellValue(ins.getAmountDue());
                row.createCell(3).setCellValue(ins.getAmountPaid() != null ? ins.getAmountPaid() : 0.0);
                row.createCell(4).setCellValue(ins.getTransactionId() != null ? ins.getTransactionId() : "-");
            }

            for (int i = 0; i < cols.length; i++) sheet.autoSizeColumn(i);

            workbook.write(out);
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Excel Generation Error: " + e.getMessage());
        }
    }

    // ========================= HELPERS =========================

    private void addTableHeader(PdfPTable table, String... headers) {
        Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, Color.WHITE);
        for (String header : headers) {
            PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
            cell.setBackgroundColor(Color.BLACK);
            cell.setPadding(5);
            cell.setHorizontalAlignment(Element.ALIGN_CENTER);
            table.addCell(cell);
        }
    }

    private void addTableCell(PdfPTable table, String label, String value) {
        table.addCell(new Phrase(label, FontFactory.getFont(FontFactory.HELVETICA_BOLD)));
        table.addCell(new Phrase(value != null ? value : ""));
    }

    /**
     * Professional method for Auction Winner & Dividend Report
     */
    public byte[] generateAuctionReport(ChitAuction auction, List<ChitMembership> participants, double dividendPerMember) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLUE);
            Paragraph title = new Paragraph("AUCTION FINALIZATION RECEIPT", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph(" "));

            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);

            addTableCell(summaryTable, "Winner Name", auction.getUser().getFullName());
            addTableCell(summaryTable, "Plan Name", auction.getChitPlan().getName());
            addTableCell(summaryTable, "Auction Month", "Month " + auction.getMonthNo());
            addTableCell(summaryTable, "Winning Bid", "INR " + String.format("%.2f", auction.getBidAmount()));
            addTableCell(summaryTable, "Total Members", String.valueOf(participants.size()));
            addTableCell(summaryTable, "Dividend per Member", "INR " + String.format("%.2f", dividendPerMember));

            document.add(summaryTable);
            document.add(new Paragraph(" "));

            Font subTitleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Color.DARK_GRAY);
            document.add(new Paragraph("DIVIDEND SUMMARY", subTitleFont));
            document.add(new Paragraph("----------------------------------------------------------"));

            PdfPTable distTable = new PdfPTable(3);
            distTable.setWidthPercentage(100);
            addTableHeader(distTable, "Member Name", "Status", "Dividend");

            for (ChitMembership member : participants) {
                distTable.addCell(member.getUser().getFullName());
                distTable.addCell(member.getUser().getId().equals(auction.getUser().getId()) ? "WINNER" : "BENEFICIARY");
                distTable.addCell("INR " + String.format("%.2f", dividendPerMember));
            }

            document.add(distTable);
            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate Auction Report: " + e.getMessage());
        }
    }
    public byte[] generatePlanReport(PlanExportDto dto) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            Document document = new Document(PageSize.A4);
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLUE);
            Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.DARK_GRAY);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 11);

            // ================= PLAN HEADER =================
            Paragraph title = new Paragraph("CHIT PLAN FULL REPORT", titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            document.add(title);
            document.add(new Paragraph(" "));

            document.add(new Paragraph("Plan Name: " + dto.getPlanName(), normalFont));
            document.add(new Paragraph("Plan Type: " + dto.getPlanType(), normalFont));
            document.add(new Paragraph("Status: " + dto.getStatus(), normalFont));
            document.add(new Paragraph("Deleted: " + (dto.isDeleted() ? "YES" : "NO"), normalFont));
            document.add(new Paragraph(" "));

            // ================= MEMBERS =================
            document.add(new Paragraph("MEMBERS", sectionFont));
            PdfPTable memberTable = new PdfPTable(4);
            memberTable.setWidthPercentage(100);
            addTableHeader(memberTable, "Name", "Phone", "Status", "Lifted");

            if (dto.getMembers() != null) {
                dto.getMembers().forEach(m -> {
                    memberTable.addCell(m.name());
                    memberTable.addCell(m.phone());
                    memberTable.addCell(m.status());
                    memberTable.addCell(m.hasLifted()
                            ? "YES (Month " + m.liftedMonth() + ")"
                            : "NO");
                });
            }
            document.add(memberTable);
            document.add(new Paragraph(" "));

            // ================= INSTALLMENTS =================
            document.add(new Paragraph("INSTALLMENTS", sectionFont));
            PdfPTable insTable = new PdfPTable(6);
            insTable.setWidthPercentage(100);
            addTableHeader(insTable,
                    "Member", "Month", "Due", "Paid", "Status", "Admin Notes");

            if (dto.getInstallments() != null) {
                dto.getInstallments().forEach(i -> {
                    insTable.addCell(i.memberName());
                    insTable.addCell(String.valueOf(i.monthNo()));
                    insTable.addCell("₹ " + i.amountDue());
                    insTable.addCell("₹ " + i.amountPaid());
                    insTable.addCell(i.status());
                    insTable.addCell(i.adminNotes() != null ? i.adminNotes() : "-");
                });
            }
            document.add(insTable);
            document.add(new Paragraph(" "));

            // ================= BIDS =================
            document.add(new Paragraph("BIDS / LIFTS", sectionFont));
            PdfPTable bidTable = new PdfPTable(4);
            bidTable.setWidthPercentage(100);
            addTableHeader(bidTable,
                    "Member", "Month", "Prize", "Status");

            if (dto.getBids() != null) {
                dto.getBids().forEach(b -> {
                    bidTable.addCell(b.memberName());
                    bidTable.addCell(String.valueOf(b.monthNo()));
                    bidTable.addCell("₹ " + b.prizeAmount());
                    bidTable.addCell(b.status());
                });
            }
            document.add(bidTable);

            document.close();
            return out.toByteArray();

        } catch (Exception e) {
            throw new RuntimeException("Plan PDF generation failed", e);
        }
    }


}