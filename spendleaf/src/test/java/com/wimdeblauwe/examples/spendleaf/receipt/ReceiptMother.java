package com.wimdeblauwe.examples.spendleaf.receipt;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.ReceiptUpload;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.util.unit.DataSize;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.UUID;

public class ReceiptMother {

    public static final Instant UPLOADED_AT = Instant.parse("2026-11-10T08:30:00Z");

    public static Receipt receipt(ExpenseId expenseId, String fileName) {
        return receipt(expenseId, fileName, UPLOADED_AT);
    }

    public static Receipt receipt(ExpenseId expenseId, String fileName, Instant uploadedAt) {
        return new Receipt(new ReceiptId(UUID.randomUUID()), expenseId, fileName, MediaType.APPLICATION_PDF,
                           DataSize.ofKilobytes(120), uploadedAt);
    }

    /**
     * A PDF with the file name as its content, so each upload has different content.
     */
    public static ReceiptUpload upload(String fileName) {
        return upload(fileName, MediaType.APPLICATION_PDF);
    }

    public static ReceiptUpload upload(String fileName, MediaType contentType) {
        byte[] content = content(fileName);
        return new ReceiptUpload(fileName, contentType, DataSize.ofBytes(content.length), new ByteArrayResource(content));
    }

    public static byte[] content(String fileName) {
        return ("Content of " + fileName).getBytes(StandardCharsets.UTF_8);
    }
}
