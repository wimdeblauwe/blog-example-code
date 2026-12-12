package com.wimdeblauwe.examples.spendleaf.expense;

import org.springframework.util.Assert;

/**
 * Why a manager rejected an expense, for the employee to read.
 */
public record RejectionReason(String value) {
    public static final int MAX_LENGTH = 500;

    public RejectionReason {
        Assert.hasText(value, "The RejectionReason value should not be blank");
        Assert.isTrue(value.length() <= MAX_LENGTH,
                      "The RejectionReason value should be at most " + MAX_LENGTH + " characters");
    }
}
