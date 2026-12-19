package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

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

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@UseCaseWithoutTransaction
public class AddReceipts {
    private static final Logger LOGGER = LoggerFactory.getLogger(AddReceipts.class);

    private final ExpenseRepository expenseRepository;
    private final ReceiptRepository receiptRepository;
    private final ReceiptStorage storage;
    private final TransactionOperations transaction;

    public AddReceipts(ExpenseRepository expenseRepository,
                       ReceiptRepository receiptRepository,
                       ReceiptStorage storage,
                       TransactionOperations transaction) {
        this.expenseRepository = expenseRepository;
        this.receiptRepository = receiptRepository;
        this.storage = storage;
        this.transaction = transaction;
    }

    /**
     * Adds the receipts to an expense of the owner that is still a draft.
     * The content is stored outside a transaction, before the receipts are saved in a short transaction.
     * When saving fails, the content that was already stored is removed again.
     */
    public List<Receipt> execute(Username owner, AddReceiptsParameters parameters) {
        ExpenseId expenseId = parameters.expenseId();
        // Fails before anything is uploaded
        transaction.executeWithoutResult(status -> validateCanAddReceipts(owner, expenseId));

        Instant uploadedAt = Instant.now();
        List<Receipt> receipts = new ArrayList<>();
        try {
            for (ReceiptUpload upload : parameters.uploads()) {
                ReceiptId id = receiptRepository.nextId();
                storage.store(id, upload.content());
                receipts.add(new Receipt(id, expenseId, upload.fileName(), upload.contentType(), upload.size(),
                                         uploadedAt));
            }
            transaction.executeWithoutResult(status -> {
                // The expense may have been submitted while the files were uploading
                validateCanAddReceipts(owner, expenseId);
                receipts.forEach(receiptRepository::save);
            });
        } catch (RuntimeException e) {
            receipts.forEach(receipt -> removeContent(receipt.getId(), e));
            throw e;
        }
        return receipts;
    }

    private void validateCanAddReceipts(Username owner, ExpenseId expenseId) {
        expenseRepository.getByIdAndOwner(expenseId, owner).validateIsDraft();
    }

    /**
     * Removes content that has no receipt. When that fails as well, the content stays behind as an orphan, which
     * nobody can reach.
     */
    private void removeContent(ReceiptId id, RuntimeException cause) {
        try {
            storage.delete(id);
        } catch (RuntimeException e) {
            LOGGER.warn("Could not remove the content of receipt {}, it is left behind", id.getId(), e);
            cause.addSuppressed(e);
        }
    }
}
