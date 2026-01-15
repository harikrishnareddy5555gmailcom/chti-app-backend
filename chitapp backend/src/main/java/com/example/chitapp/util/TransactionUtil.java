package com.example.chitapp.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public class TransactionUtil {

    public static String generateTxnId() {
        return "TXN" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmm"))
                + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}
