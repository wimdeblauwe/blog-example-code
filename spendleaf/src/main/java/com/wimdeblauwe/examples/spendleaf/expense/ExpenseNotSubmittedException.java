package com.wimdeblauwe.examples.spendleaf.expense;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when an expense is approved or rejected that is not waiting for approval.
 */
@ResponseStatus(HttpStatus.CONFLICT)
public class ExpenseNotSubmittedException extends RuntimeException {

    public ExpenseNotSubmittedException(ExpenseId id, ExpenseStatus status) {
        super("Expense with id %s is %s, only a submitted expense can be approved or rejected".formatted(id.getId(), status));
    }
}
