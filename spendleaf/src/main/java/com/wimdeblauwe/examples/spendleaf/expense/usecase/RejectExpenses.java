package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.RejectionReason;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;

import java.util.List;

@UseCase
public class RejectExpenses {
    private final ExpenseRepository repository;

    public RejectExpenses(ExpenseRepository repository) {
        this.repository = repository;
    }

    /**
     * Rejects all the expenses, or none of them: when one can't be rejected, the transaction rolls back.
     */
    public List<Expense> execute(Username manager, List<ExpenseId> ids, RejectionReason reason) {
        List<Expense> expenses = ids.stream().map(repository::getById).toList();
        for (Expense expense : expenses) {
            expense.reject(manager, reason);
            repository.save(expense);
        }
        return expenses;
    }
}
