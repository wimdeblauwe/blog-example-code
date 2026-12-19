package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.test.SpendleafDataJpaTest;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.util.unit.DataSize;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.UPLOADED_AT;
import static com.wimdeblauwe.examples.spendleaf.receipt.ReceiptMother.receipt;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@SpendleafDataJpaTest
class JpaReceiptRepositoryTest {

    @Autowired
    private JpaReceiptRepository repository;
    @Autowired
    private ExpenseRepository expenseRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void testSave() {
        ExpenseId expenseId = saveExpense();
        ReceiptId id = repository.nextId();
        repository.save(new Receipt(id, expenseId, "hotel-ghent.pdf", MediaType.APPLICATION_PDF,
                                    DataSize.ofKilobytes(120), Instant.parse("2026-11-10T08:30:00Z")));
        entityManager.flush();
        entityManager.clear();

        Receipt receipt = repository.getById(id);
        assertThat(receipt.getExpenseId()).isEqualTo(expenseId);
        assertThat(receipt.getFileName()).isEqualTo("hotel-ghent.pdf");
        assertThat(receipt.getContentType()).isEqualTo(MediaType.APPLICATION_PDF);
        assertThat(receipt.getSize()).isEqualTo(DataSize.ofKilobytes(120));
        assertThat(receipt.getUploadedAt()).isEqualTo(Instant.parse("2026-11-10T08:30:00Z"));
    }

    @Test
    void testGetById_unknownId() {
        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> repository.getById(new ReceiptId(UUID.randomUUID())));
    }

    @Test
    void testFindAllByExpenseId_oldestFirst() {
        ExpenseId expenseId = saveExpense();
        ExpenseId otherExpenseId = saveExpense();
        repository.save(receipt(expenseId, "taxi.pdf", UPLOADED_AT.plusSeconds(60)));
        repository.save(receipt(expenseId, "parking.pdf", UPLOADED_AT));
        repository.save(receipt(expenseId, "hotel.pdf", UPLOADED_AT));
        repository.save(receipt(otherExpenseId, "lunch.pdf", UPLOADED_AT));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAllByExpenseId(expenseId))
                .extracting(Receipt::getFileName)
                .containsExactly("hotel.pdf", "parking.pdf", "taxi.pdf");
    }

    @Test
    void testCountByExpenseIds() {
        ExpenseId twoReceipts = saveExpense();
        ExpenseId oneReceipt = saveExpense();
        ExpenseId noReceipts = saveExpense();
        ExpenseId notAsked = saveExpense();
        repository.save(receipt(twoReceipts, "hotel.pdf"));
        repository.save(receipt(twoReceipts, "taxi.pdf"));
        repository.save(receipt(oneReceipt, "lunch.pdf"));
        repository.save(receipt(notAsked, "parking.pdf"));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.countByExpenseIds(List.of(twoReceipts, oneReceipt, noReceipts)))
                .isEqualTo(Map.of(twoReceipts, 2, oneReceipt, 1));
    }

    @Test
    void testCountByExpenseIds_noExpenses() {
        assertThat(repository.countByExpenseIds(List.of())).isEmpty();
    }

    @Test
    void testDelete() {
        Receipt receipt = receipt(saveExpense(), "hotel.pdf");
        repository.save(receipt);
        entityManager.flush();

        repository.delete(repository.getById(receipt.getId()));
        entityManager.flush();
        entityManager.clear();

        assertThatExceptionOfType(ReceiptNotFoundException.class)
                .isThrownBy(() -> repository.getById(receipt.getId()));
    }

    private ExpenseId saveExpense() {
        ExpenseId id = expenseRepository.nextId();
        expenseRepository.save(expense().id(id).build());
        return id;
    }
}
