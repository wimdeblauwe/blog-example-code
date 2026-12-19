package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;

import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface ReceiptRepository {
    ReceiptId nextId();

    void save(Receipt receipt);

    Receipt getById(ReceiptId id);

    /**
     * Finds the receipts of the expense, the oldest first.
     */
    List<Receipt> findAllByExpenseId(ExpenseId expenseId);

    /**
     * Counts the receipts of each expense. An expense without receipts is not in the map.
     */
    Map<ExpenseId, Integer> countByExpenseIds(Collection<ExpenseId> expenseIds);

    void delete(Receipt receipt);

    void deleteAll();
}
