package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;

import java.util.List;

@UseCase(readOnly = true)
public class GetReceipts {
    private final ExpenseRepository expenseRepository;
    private final ReceiptRepository receiptRepository;

    public GetReceipts(ExpenseRepository expenseRepository, ReceiptRepository receiptRepository) {
        this.expenseRepository = expenseRepository;
        this.receiptRepository = receiptRepository;
    }

    /**
     * Gets the receipts of the expense, if the user can see the expense.
     *
     * @param manager whether the user is a manager
     */
    public List<Receipt> execute(Username user, boolean manager, ExpenseId expenseId) {
        Expense expense = expenseRepository.getById(expenseId);
        if (!expense.isVisibleTo(user, manager)) {
            throw new ExpenseNotFoundException(expenseId);
        }
        return receiptRepository.findAllByExpenseId(expenseId);
    }
}
