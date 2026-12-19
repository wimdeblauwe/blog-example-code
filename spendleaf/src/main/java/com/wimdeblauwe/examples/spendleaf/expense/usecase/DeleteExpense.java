package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCaseWithoutTransaction;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.ReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.ReceiptStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionOperations;

import java.util.ArrayList;
import java.util.List;

@UseCaseWithoutTransaction
public class DeleteExpense {
    private static final Logger LOGGER = LoggerFactory.getLogger(DeleteExpense.class);

    private final ExpenseRepository repository;
    private final ReceiptRepository receiptRepository;
    private final ReceiptStorage receiptStorage;
    private final TransactionOperations transaction;

    public DeleteExpense(ExpenseRepository repository,
                         ReceiptRepository receiptRepository,
                         ReceiptStorage receiptStorage,
                         TransactionOperations transaction) {
        this.repository = repository;
        this.receiptRepository = receiptRepository;
        this.receiptStorage = receiptStorage;
        this.transaction = transaction;
    }

    /**
     * Deletes the expense with its receipts, and returns it, so the caller can say what was deleted.
     * The expense and its receipts are deleted in a short transaction, the content of the receipts is removed after it.
     */
    public Expense execute(Username owner, ExpenseId id) {
        List<ReceiptId> receiptIds = new ArrayList<>();
        Expense expense = transaction.execute(status -> {
            Expense result = repository.getByIdAndOwner(id, owner);
            result.validateIsDraft();
            for (Receipt receipt : receiptRepository.findAllByExpenseId(id)) {
                receiptRepository.delete(receipt);
                receiptIds.add(receipt.getId());
            }
            repository.delete(result);
            return result;
        });
        // Only reached when the transaction committed
        receiptIds.forEach(this::removeContent);
        return expense;
    }

    private void removeContent(ReceiptId id) {
        try {
            receiptStorage.delete(id);
        } catch (RuntimeException e) {
            // The expense is gone already, so this does not fail the request
            LOGGER.warn("Could not remove the content of receipt {}, it is left behind", id.getId(), e);
        }
    }
}
