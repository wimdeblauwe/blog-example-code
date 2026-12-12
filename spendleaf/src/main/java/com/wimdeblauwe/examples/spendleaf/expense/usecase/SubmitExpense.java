package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;

@UseCase
public class SubmitExpense {
    private final ExpenseRepository repository;

    public SubmitExpense(ExpenseRepository repository) {
        this.repository = repository;
    }

    /**
     * Submits the expense for approval, and returns it, so the caller can show the new status.
     */
    public Expense execute(Username owner, ExpenseId id) {
        Expense expense = repository.getByIdAndOwner(id, owner);
        expense.submit();
        repository.save(expense);
        return expense;
    }
}
