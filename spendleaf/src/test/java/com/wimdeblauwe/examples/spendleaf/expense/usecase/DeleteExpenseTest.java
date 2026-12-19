package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotDraftException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.InMemoryReceiptRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.storage.InMemoryReceiptStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.transaction.support.TransactionOperations;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.content;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class DeleteExpenseTest {

    private InMemoryExpenseRepository expenseRepository;
    private InMemoryReceiptRepository receiptRepository;

    @BeforeEach
    void setUp() {
        expenseRepository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        receiptRepository = new InMemoryReceiptRepository();
    }

    @Test
    void testDelete() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);
        ReceiptId receiptId = saveReceipt(id, storage);

        deleteExpense(storage).execute(ALICE, id);

        assertThat(expenseRepository.count()).isZero();
        assertThat(receiptRepository.count()).isZero();
        assertThat(storage.contains(receiptId)).isFalse();
    }

    @Test
    void testDelete_expenseOfSomebodyElse() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);
        ReceiptId receiptId = saveReceipt(id, storage);

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> deleteExpense(storage).execute(BOB, id));
        assertThat(receiptRepository.count()).isOne();
        assertThat(storage.contains(receiptId)).isTrue();
    }

    @Test
    void testDelete_notDraft() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId id = saveExpense(ExpenseStatus.SUBMITTED);
        ReceiptId receiptId = saveReceipt(id, storage);

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(() -> deleteExpense(storage).execute(ALICE, id));
        assertThat(receiptRepository.count()).isOne();
        assertThat(storage.contains(receiptId)).isTrue();
    }

    @Test
    void testDelete_storageFails() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage() {
            @Override
            public void delete(ReceiptId id) {
                throw new IllegalStateException("The storage is down");
            }
        };
        ExpenseId id = saveExpense(ExpenseStatus.DRAFT);
        ReceiptId receiptId = saveReceipt(id, storage);

        deleteExpense(storage).execute(ALICE, id);

        // The expense and its receipts are gone, the content is left behind
        assertThat(expenseRepository.count()).isZero();
        assertThat(receiptRepository.count()).isZero();
        assertThat(storage.contains(receiptId)).isTrue();
    }

    private DeleteExpense deleteExpense(InMemoryReceiptStorage storage) {
        return new DeleteExpense(expenseRepository, receiptRepository, storage, TransactionOperations.withoutTransaction());
    }

    private ExpenseId saveExpense(ExpenseStatus status) {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).owner(ALICE).status(status).build());
        return id;
    }

    private ReceiptId saveReceipt(ExpenseId expenseId, InMemoryReceiptStorage storage) {
        Receipt receipt = receipt(expenseId, "hotel.pdf");
        receiptRepository.save(receipt);
        storage.store(receipt.getId(), new ByteArrayResource(content("hotel.pdf")));
        return receipt.getId();
    }
}
