package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import org.springframework.core.io.InputStreamSource;
import org.springframework.http.MediaType;
import org.springframework.util.Assert;
import org.springframework.util.unit.DataSize;

/**
 * A file that the user uploads as a receipt.
 */
public record ReceiptUpload(String fileName, MediaType contentType, DataSize size, InputStreamSource content) {
    public ReceiptUpload {
        Assert.hasText(fileName, "The fileName should not be blank");
        Assert.isTrue(fileName.length() <= Receipt.MAX_FILE_NAME_LENGTH,
                      "The fileName should be at most " + Receipt.MAX_FILE_NAME_LENGTH + " characters");
        Assert.notNull(contentType, "The contentType should not be null");
        Assert.isTrue(Receipt.isAllowedContentType(contentType), "The contentType " + contentType + " is not allowed");
        Assert.notNull(size, "The size should not be null");
        Assert.isTrue(size.toBytes() > 0, "The file should not be empty");
        Assert.isTrue(size.compareTo(Receipt.MAX_SIZE) <= 0, "The file should be at most " + Receipt.MAX_SIZE);
        Assert.notNull(content, "The content should not be null");
    }
}
