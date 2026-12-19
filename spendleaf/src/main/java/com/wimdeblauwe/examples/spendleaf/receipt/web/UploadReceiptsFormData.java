package com.wimdeblauwe.examples.spendleaf.receipt.web;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.AddReceiptsParameters;
import com.wimdeblauwe.examples.spendleaf.receipt.usecase.ReceiptUpload;
import org.springframework.http.MediaType;
import org.springframework.util.StringUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The form of the Receipts card. Public, because the edit page of an expense shows the card as well.
 */
public class UploadReceiptsFormData {
    @NotEmptyFiles
    @ReceiptContentTypes
    private List<MultipartFile> files = new ArrayList<>();

    public AddReceiptsParameters toParameters(ExpenseId expenseId) {
        return new AddReceiptsParameters(expenseId, files.stream()
                .filter(file -> !file.isEmpty())
                .map(UploadReceiptsFormData::toUpload)
                .toList());
    }

    private static ReceiptUpload toUpload(MultipartFile file) {
        return new ReceiptUpload(fileName(file),
                                 MediaType.parseMediaType(Objects.requireNonNull(file.getContentType())),
                                 DataSize.ofBytes(file.getSize()),
                                 file);
    }

    /**
     * The name of the file without any folders, which some browsers send along.
     */
    private static String fileName(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        String fileName = originalFilename != null ? StringUtils.getFilename(StringUtils.cleanPath(originalFilename)) : null;
        return StringUtils.hasText(fileName) ? fileName : "receipt";
    }

    public List<MultipartFile> getFiles() {
        return files;
    }

    public void setFiles(List<MultipartFile> files) {
        this.files = files;
    }
}
