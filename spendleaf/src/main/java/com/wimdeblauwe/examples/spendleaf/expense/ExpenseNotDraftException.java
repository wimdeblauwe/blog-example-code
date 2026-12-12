package com.wimdeblauwe.examples.spendleaf.expense;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an expense is changed, submitted or deleted after it was submitted.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ExpenseNotDraftException extends RuntimeException {

    public ExpenseNotDraftException(ExpenseId id, ExpenseStatus status) {
        super("Expense with id %s is %s, only a draft can be changed".formatted(id.getId(), status));
    }
}
