package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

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
import org.springframework.core.io.InputStreamSource;
import org.springframework.http.MediaType;
import org.springframework.transaction.support.TransactionOperations;

import java.util.List;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.content;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.upload;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.groups.Tuple.tuple;

class AddReceiptsTest {

    private InMemoryExpenseRepository expenseRepository;
    private InMemoryReceiptRepository receiptRepository;

    @BeforeEach
    void setUp() {
        expenseRepository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        receiptRepository = new InMemoryReceiptRepository();
    }

    @Test
    void testAdd() throws Exception {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId expenseId = saveExpense(ExpenseStatus.DRAFT);

        List<Receipt> receipts = addReceipts(storage).execute(ALICE, new AddReceiptsParameters(
                expenseId, List.of(upload("hotel.pdf"), upload("taxi.png", MediaType.IMAGE_PNG))));

        assertThat(receiptRepository.findAllByExpenseId(expenseId))
                .extracting(Receipt::getFileName, Receipt::getContentType)
                .containsExactly(tuple("hotel.pdf", MediaType.APPLICATION_PDF),
                                 tuple("taxi.png", MediaType.IMAGE_PNG));
        assertThat(receipts).hasSize(2);
        assertThat(storage.load(receipts.getFirst().getId()).getContentAsByteArray()).isEqualTo(content("hotel.pdf"));
    }

    @Test
    void testAdd_expenseOfSomebodyElse() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId expenseId = saveExpense(ExpenseStatus.DRAFT);

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> addReceipts(storage).execute(BOB, new AddReceiptsParameters(
                        expenseId, List.of(upload("hotel.pdf")))));
        assertThat(storage.count()).isZero();
        assertThat(receiptRepository.count()).isZero();
    }

    @Test
    void testAdd_notDraft() {
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage();
        ExpenseId expenseId = saveExpense(ExpenseStatus.SUBMITTED);

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(() -> addReceipts(storage).execute(ALICE, new AddReceiptsParameters(
                        expenseId, List.of(upload("hotel.pdf")))));
        assertThat(storage.count()).isZero();
    }

    @Test
    void testAdd_submittedDuringUpload() {
        ExpenseId expenseId = saveExpense(ExpenseStatus.DRAFT);
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage() {
            @Override
            public void store(ReceiptId id, InputStreamSource content) {
                super.store(id, content);
                expenseRepository.getById(expenseId).submit();
            }
        };

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(() -> addReceipts(storage).execute(ALICE, new AddReceiptsParameters(
                        expenseId, List.of(upload("hotel.pdf")))));
        // The content that was stored is removed again
        assertThat(storage.count()).isZero();
        assertThat(receiptRepository.count()).isZero();
    }

    @Test
    void testAdd_storageFailsOnSecondFile() {
        ExpenseId expenseId = saveExpense(ExpenseStatus.DRAFT);
        InMemoryReceiptStorage storage = new InMemoryReceiptStorage() {
            @Override
            public void store(ReceiptId id, InputStreamSource content) {
                if (count() == 1) {
                    throw new IllegalStateException("The storage is down");
                }
                super.store(id, content);
            }
        };

        assertThatExceptionOfType(IllegalStateException.class)
                .isThrownBy(() -> addReceipts(storage).execute(ALICE, new AddReceiptsParameters(
                        expenseId, List.of(upload("hotel.pdf"), upload("taxi.pdf")))));
        assertThat(storage.count()).isZero();
        assertThat(receiptRepository.count()).isZero();
    }

    private AddReceipts addReceipts(InMemoryReceiptStorage storage) {
        return new AddReceipts(expenseRepository, receiptRepository, storage, TransactionOperations.withoutTransaction());
    }

    private ExpenseId saveExpense(ExpenseStatus status) {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).owner(ALICE).status(status).build());
        return id;
    }

}
