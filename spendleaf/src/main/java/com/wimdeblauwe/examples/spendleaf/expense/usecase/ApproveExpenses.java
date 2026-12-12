package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;

import java.util.List;

@UseCase
public class ApproveExpenses {
    private final ExpenseRepository repository;

    public ApproveExpenses(ExpenseRepository repository) {
        this.repository = repository;
    }

    /**
     * Approves all the expenses, or none of them: when one can't be approved, the transaction rolls back.
     */
    public List<Expense> execute(Username manager, List<ExpenseId> ids) {
        List<Expense> expenses = ids.stream().map(repository::getById).toList();
        for (Expense expense : expenses) {
            expense.approve(manager);
            repository.save(expense);
        }
        return expenses;
    }
}
