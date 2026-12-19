package com.wimdeblauwe.examples.spendleaf.receipt.web;

import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;
import org.springframework.http.InvalidMediaTypeException;
import org.springframework.http.MediaType;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Checks the content type that the browser sends with each file. The browser derives it from the file name, so this
 * does not prove what is inside the file: Spendleaf always sends a receipt back as a download.
 */
class ReceiptContentTypesValidator implements ConstraintValidator<ReceiptContentTypes, List<MultipartFile>> {
    @Override
    public boolean isValid(@Nullable List<MultipartFile> files, ConstraintValidatorContext context) {
        if (files == null) {
            return true;
        }
        return files.stream()
                .filter(file -> !file.isEmpty())
                .allMatch(ReceiptContentTypesValidator::isAllowed);
    }

    private static boolean isAllowed(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType == null) {
            return false;
        }
        try {
            return Receipt.isAllowedContentType(MediaType.parseMediaType(contentType));
        } catch (InvalidMediaTypeException e) {
            return false;
        }
    }
}
