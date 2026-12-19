package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCaseWithoutTransaction;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.ReceiptStorage;
import org.springframework.transaction.support.TransactionOperations;

@UseCaseWithoutTransaction
public class GetReceiptContent {
    private final ExpenseRepository expenseRepository;
    private final ReceiptRepository receiptRepository;
    private final ReceiptStorage storage;
    private final TransactionOperations transaction;

    public GetReceiptContent(ExpenseRepository expenseRepository,
                             ReceiptRepository receiptRepository,
                             ReceiptStorage storage,
                             TransactionOperations transaction) {
        this.expenseRepository = expenseRepository;
        this.receiptRepository = receiptRepository;
        this.storage = storage;
        this.transaction = transaction;
    }

    /**
     * Gets the receipt with its content, if the user can see the expense of the receipt.
     * The content is loaded outside the transaction.
     *
     * @param manager whether the user is a manager
     */
    public ReceiptContent execute(Username user, boolean manager, ReceiptId id) {
        Receipt receipt = transaction.execute(status -> {
            Receipt result = receiptRepository.getById(id);
            Expense expense = expenseRepository.getById(result.getExpenseId());
            if (!expense.isVisibleTo(user, manager)) {
                throw new ReceiptNotFoundException(id);
            }
            return result;
        });
        return new ReceiptContent(receipt, storage.load(id));
    }
}
