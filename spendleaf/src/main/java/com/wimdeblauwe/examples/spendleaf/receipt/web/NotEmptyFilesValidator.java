package com.wimdeblauwe.examples.spendleaf.receipt.web;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.jspecify.annotations.Nullable;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

class NotEmptyFilesValidator implements ConstraintValidator<NotEmptyFiles, List<MultipartFile>> {
    @Override
    public boolean isValid(@Nullable List<MultipartFile> files, ConstraintValidatorContext context) {
        return files != null && files.stream().anyMatch(file -> !file.isEmpty());
    }
}
