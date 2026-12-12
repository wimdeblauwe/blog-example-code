package com.wimdeblauwe.examples.spendleaf.expense;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Thrown when a manager approves or rejects an expense of their own.
 */
@ResponseStatus(HttpStatus.FORBIDDEN)
public class OwnExpenseDecisionException extends RuntimeException {

    public OwnExpenseDecisionException(ExpenseId id) {
        super("Expense with id %s can't be approved or rejected by its owner".formatted(id.getId()));
    }
}
