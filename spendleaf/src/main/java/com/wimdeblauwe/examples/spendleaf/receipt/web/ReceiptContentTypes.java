package com.wimdeblauwe.examples.spendleaf.receipt.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Every file with content has a type that a receipt can have.
 *
 * @see com.wimdeblauwe.examples.spendleaf.receipt.Receipt#ALLOWED_CONTENT_TYPES
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ReceiptContentTypesValidator.class)
public @interface ReceiptContentTypes {
    String message() default "A receipt can only be a PDF, PNG or JPG file.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
