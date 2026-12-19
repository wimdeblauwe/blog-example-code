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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

@UseCaseWithoutTransaction
public class RemoveReceipt {
    private static final Logger LOGGER = LoggerFactory.getLogger(RemoveReceipt.class);

    private final ExpenseRepository expenseRepository;
    private final ReceiptRepository receiptRepository;
    private final ReceiptStorage storage;
    private final TransactionOperations transaction;

    public RemoveReceipt(ExpenseRepository expenseRepository,
                         ReceiptRepository receiptRepository,
                         ReceiptStorage storage,
                         TransactionOperations transaction) {
        this.expenseRepository = expenseRepository;
        this.receiptRepository = receiptRepository;
        this.storage = storage;
        this.transaction = transaction;
    }

    /**
     * Removes a receipt of an expense of the owner that is still a draft, and returns it.
     * The receipt is deleted in a short transaction first, and its content is removed after that.
     */
    public Receipt execute(Username owner, ReceiptId id) {
        Receipt receipt = transaction.execute(status -> {
            Receipt result = receiptRepository.getById(id);
            Expense expense = expenseRepository.getById(result.getExpenseId());
            if (!expense.getOwner().equals(owner)) {
                throw new ReceiptNotFoundException(id);
            }
            expense.validateIsDraft();
            receiptRepository.delete(result);
            return result;
        });
        try {
            storage.delete(id);
        } catch (RuntimeException e) {
            // The receipt is gone already, so this does not fail the request
            LOGGER.warn("Could not remove the content of receipt {}, it is left behind", id.getId(), e);
        }
        return receipt;
    }
}
