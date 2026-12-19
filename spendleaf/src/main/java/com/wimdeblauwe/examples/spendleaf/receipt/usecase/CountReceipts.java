package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;

import java.util.Collection;
import java.util.Map;

@UseCase(readOnly = true)
public class CountReceipts {
    private final ReceiptRepository repository;

    public CountReceipts(ReceiptRepository repository) {
        this.repository = repository;
    }

    /**
     * Counts the receipts of each expense, for a list that shows how many receipts an expense has. Only the number:
     * the receipts themselves come from {@link GetReceipts}, which checks who may see them.
     *
     * @return the number of receipts per expense; an expense without receipts is not in the map
     */
    public Map<ExpenseId, Integer> execute(Collection<ExpenseId> expenseIds) {
        return repository.countByExpenseIds(expenseIds);
    }
}
