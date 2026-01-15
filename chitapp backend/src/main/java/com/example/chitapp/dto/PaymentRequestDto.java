package com.example.chitapp.dto;

import java.time.LocalDate;

public class PaymentRequestDto {

    private String notes;

    // ✅ New field: allow admin to store past payment date
    // If null -> backend can default to today/now (we will handle in service/controller)
    private LocalDate paymentDate;

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }
}
