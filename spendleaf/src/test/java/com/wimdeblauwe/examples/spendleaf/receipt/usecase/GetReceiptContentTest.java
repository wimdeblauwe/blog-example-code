package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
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
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.content;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class GetReceiptContentTest {

    private InMemoryExpenseRepository expenseRepository;
    private InMemoryReceiptRepository receiptRepository;
    private InMemoryReceiptStorage storage;
    private GetReceiptContent getReceiptContent;

    @BeforeEach
    void setUp() {
        expenseRepository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        receiptRepository = new InMemoryReceiptRepository();
        storage = new InMemoryReceiptStorage();
        getReceiptContent = new GetReceiptContent(expenseRepository, receiptRepository, storage,
                                                  TransactionOperations.withoutTransaction());
    }

    @Test
    void testGet_owner() throws Exception {
        ReceiptId id = saveReceipt(ExpenseStatus.DRAFT);

        ReceiptContent result = getReceiptContent.execute(ALICE, false, id);

        assertThat(result.receipt().getFileName()).isEqualTo("hotel.pdf");
        assertThat(result.content().getContentAsByteArray()).isEqualTo(content("hotel.pdf"));
    }

    @Test
    void testGet_managerSubmittedExpense() {
        ReceiptId id = saveReceipt(ExpenseStatus.SUBMITTED);

        assertThat(getReceiptContent.execute(CAROL, true, id).receipt().getId()).isEqualTo(id);
    }

    @Test
    void testGet_employeeOfSomebodyElse() {
        ReceiptId id = saveReceipt(ExpenseStatus.SUBMITTED);

        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> getReceiptContent.execute(BOB, false, id));
    }

    private ReceiptId saveReceipt(ExpenseStatus status) {
        ExpenseId expenseId = expenseRepository.nextId();
        expenseRepository.save(expense().id(expenseId).owner(ALICE).status(status).build());
        Receipt receipt = receipt(expenseId, "hotel.pdf");
        receiptRepository.save(receipt);
        storage.store(receipt.getId(), new ByteArrayResource(content("hotel.pdf")));
        return receipt.getId();
    }
}
