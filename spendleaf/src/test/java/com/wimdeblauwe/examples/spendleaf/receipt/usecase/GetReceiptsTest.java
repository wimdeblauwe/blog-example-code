package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.repository.InMemoryReceiptRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.UPLOADED_AT;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class GetReceiptsTest {

    private InMemoryExpenseRepository expenseRepository;
    private InMemoryReceiptRepository receiptRepository;
    private GetReceipts getReceipts;

    @BeforeEach
    void setUp() {
        expenseRepository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        receiptRepository = new InMemoryReceiptRepository();
        getReceipts = new GetReceipts(expenseRepository, receiptRepository);
    }

    @Test
    void testGet_owner() {
        ExpenseId expenseId = saveExpenseWithReceipts(ExpenseStatus.DRAFT);

        assertThat(getReceipts.execute(ALICE, false, expenseId))
                .extracting(Receipt::getFileName)
                .containsExactly("hotel.pdf", "taxi.pdf");
    }

    @Test
    void testGet_managerSubmittedExpense() {
        ExpenseId expenseId = saveExpenseWithReceipts(ExpenseStatus.SUBMITTED);

        assertThat(getReceipts.execute(CAROL, true, expenseId)).hasSize(2);
    }

    @Test
    void testGet_managerDraftOfSomebodyElse() {
        ExpenseId expenseId = saveExpenseWithReceipts(ExpenseStatus.DRAFT);

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> getReceipts.execute(CAROL, true, expenseId));
    }

    @Test
    void testGet_employeeSubmittedExpenseOfSomebodyElse() {
        ExpenseId expenseId = saveExpenseWithReceipts(ExpenseStatus.SUBMITTED);

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> getReceipts.execute(BOB, false, expenseId));
    }

    private ExpenseId saveExpenseWithReceipts(ExpenseStatus status) {
        ExpenseId expenseId = expenseRepository.nextId();
        expenseRepository.save(expense().id(expenseId).owner(ALICE).status(status).build());
        receiptRepository.save(receipt(expenseId, "taxi.pdf", UPLOADED_AT.plusSeconds(60)));
        receiptRepository.save(receipt(expenseId, "hotel.pdf", UPLOADED_AT));
        return expenseId;
    }
}
