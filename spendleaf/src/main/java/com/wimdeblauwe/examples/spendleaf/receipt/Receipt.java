package com.wimdeblauwe.examples.spendleaf.receipt;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import io.github.wimdeblauwe.jpearl.AbstractEntity;
import jakarta.persistence.Entity;
import org.springframework.http.MediaType;
import org.springframework.util.Assert;
import org.springframework.util.unit.DataSize;

import java.time.Instant;
import java.util.List;

/**
 * A receipt of an expense: what the application shows and checks about the file.
 * The content of the file is in the {@code ReceiptStorage}, under the id of the receipt.
 */
@Entity
public class Receipt extends AbstractEntity<ReceiptId> {
    public static final DataSize MAX_SIZE = DataSize.ofMegabytes(10);
    public static final int MAX_FILE_NAME_LENGTH = 255;
    public static final List<MediaType> ALLOWED_CONTENT_TYPES = List.of(MediaType.APPLICATION_PDF,
                                                                         MediaType.IMAGE_PNG,
                                                                         MediaType.IMAGE_JPEG);

    private ExpenseId expenseId;
    private String fileName;
    private MediaType contentType;
    private DataSize size;
    private Instant uploadedAt;

    protected Receipt() {
    }

    public Receipt(ReceiptId id,
                   ExpenseId expenseId,
                   String fileName,
                   MediaType contentType,
                   DataSize size,
                   Instant uploadedAt) {
        super(id);
        Assert.notNull(expenseId, "The expenseId should not be null");
        Assert.hasText(fileName, "The fileName should not be blank");
        Assert.notNull(contentType, "The contentType should not be null");
        Assert.notNull(size, "The size should not be null");
        Assert.notNull(uploadedAt, "The uploadedAt should not be null");
        this.expenseId = expenseId;
        this.fileName = fileName;
        this.contentType = contentType;
        this.size = size;
        this.uploadedAt = uploadedAt;
    }

    /**
     * Whether a file of this type can be a receipt. Parameters like {@code charset} don't matter.
     */
    public static boolean isAllowedContentType(MediaType contentType) {
        return ALLOWED_CONTENT_TYPES.stream().anyMatch(allowed -> allowed.equalsTypeAndSubtype(contentType));
    }

    public ExpenseId getExpenseId() {
        return expenseId;
    }

    public String getFileName() {
        return fileName;
    }

    public MediaType getContentType() {
        return contentType;
    }

    public DataSize getSize() {
        return size;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }
}
