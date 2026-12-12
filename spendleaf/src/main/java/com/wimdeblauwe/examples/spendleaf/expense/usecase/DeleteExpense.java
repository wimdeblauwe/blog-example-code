package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;

@UseCase
public class DeleteExpense {
    private final ExpenseRepository repository;

    public DeleteExpense(ExpenseRepository repository) {
        this.repository = repository;
    }

    /**
     * Deletes the expense, and returns it, so the caller can say what was deleted.
     */
    public Expense execute(Username owner, ExpenseId id) {
        Expense expense = repository.getByIdAndOwner(id, owner);
        expense.validateIsDraft();
        repository.delete(expense);
        return expense;
    }
}
