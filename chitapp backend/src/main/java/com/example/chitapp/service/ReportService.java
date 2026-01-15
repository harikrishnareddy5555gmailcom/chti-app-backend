package com.example.chitapp.service;

import com.example.chitapp.entity.Installment;
import com.example.chitapp.entity.User;
import com.example.chitapp.repository.InstallmentRepository;
import com.example.chitapp.repository.UserRepository;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.UnitValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final InstallmentRepository installmentRepository;
    private final UserRepository userRepository;

    public byte[] generatePassbookPdf(String email) throws IOException {
        User user = userRepository.findByEmail(email).orElseThrow();
        List<Installment> installments = installmentRepository.findByMembershipUserId(user.getId());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdf = new PdfDocument(writer);
        Document document = new Document(pdf);

        document.add(new Paragraph("Member Passbook Report").setBold().setFontSize(18));
        document.add(new Paragraph("Member: " + user.getFullName() + " (" + email + ")"));

        // Table with 4 columns matching your UI
        Table table = new Table(UnitValue.createPercentArray(new float[]{20, 40, 20, 20})).useAllAvailableWidth();
        table.addCell("Date Paid");
        table.addCell("Plan Name");
        table.addCell("Amount Paid");
        table.addCell("Status");

        for (Installment i : installments) {
            // Use paidDate and check for nulls
            table.addCell(i.getPaidDate() != null ? i.getPaidDate().toString() : "N/A");

            // Accessing plan name via membership -> name
            String planName = (i.getMembership() != null && i.getMembership().getChitPlan() != null)
                    ? i.getMembership().getChitPlan().getName() : "General Plan";
            table.addCell(planName);

            // Using amountPaid as per your entity
            table.addCell("₹" + (i.getAmountPaid() != null ? i.getAmountPaid() : 0.0));
            table.addCell(i.getPaymentStatus());
        }

        document.add(table);
        document.close();
        return baos.toByteArray();
    }
}