package com.wimdeblauwe.examples.spendleaf.receipt.web;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * At least one of the files has content. A form without a chosen file still sends one empty file.
 */
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NotEmptyFilesValidator.class)
public @interface NotEmptyFiles {
    String message() default "Choose at least one file.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
