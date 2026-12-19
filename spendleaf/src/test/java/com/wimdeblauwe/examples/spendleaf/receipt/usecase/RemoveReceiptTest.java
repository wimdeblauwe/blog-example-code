package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotDraftException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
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

class RemoveReceiptTest {

    private InMemoryExpenseRepository expenseRepository;
    private InMemoryReceiptRepository receiptRepository;

    @BeforeEach
    void setUp() {
        expenseRepository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        receiptRepository = new InMemoryReceiptRepository();
    }

    @Test
    void testRemove() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ReceiptId id = saveReceipt(ExpenseStatus.DRAFT, storage);

        Receipt receipt = removeReceipt(storage).execute(ALICE, id);

        assertThat(receipt.getId()).isEqualTo(id);
        assertThat(receiptRepository.count()).isZero();
        assertThat(storage.contains(id)).isFalse();
    }

    @Test
    void testRemove_receiptOfSomebodyElse() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ReceiptId id = saveReceipt(ExpenseStatus.DRAFT, storage);

        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> removeReceipt(storage).execute(BOB, id));
        assertThat(receiptRepository.count()).isOne();
        assertThat(storage.contains(id)).isTrue();
    }

    @Test
    void testRemove_notDraft() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ReceiptId id = saveReceipt(ExpenseStatus.SUBMITTED, storage);

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(() -> removeReceipt(storage).execute(ALICE, id));
        assertThat(receiptRepository.count()).isOne();
        assertThat(storage.contains(id)).isTrue();
    }

    @Test
    void testRemove_storageFails() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage() {
            @Override
            public void delete(ReceiptId id) {
                throw new IllegalStateException("The storage is down");
            }
        };
        ReceiptId id = saveReceipt(ExpenseStatus.DRAFT, storage);

        removeReceipt(storage).execute(ALICE, id);

        // The receipt is gone, its content is left behind for the cleanup
        assertThat(receiptRepository.count()).isZero();
        assertThat(storage.contains(id)).isTrue();
    }

    private RemoveReceipt removeReceipt(InMemoryReceiptStorage storage) {
        return new RemoveReceipt(expenseRepository, receiptRepository, storage, TransactionOperations.withoutTransaction());
    }

    private ReceiptId saveReceipt(ExpenseStatus status, InMemoryReceiptStorage storage) {
        ExpenseId expenseId = expenseRepository.nextId();
        expenseRepository.save(expense().id(expenseId).owner(ALICE).status(status).build());
        Receipt receipt = receipt(expenseId, "hotel.pdf");
        receiptRepository.save(receipt);
        storage.store(receipt.getId(), new ByteArrayResource(content("hotel.pdf")));
        return receipt.getId();
    }
}
