package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Repository
class JpaReceiptRepository implements ReceiptRepository {
    private final SpringDataJpaReceiptRepository repository;

    JpaReceiptRepository(SpringDataJpaReceiptRepository repository) {
        this.repository = repository;
    }

    @Override
    public ReceiptId nextId() {
        return new ReceiptId(UUID.randomUUID());
    }

    @Override
    public void save(Receipt receipt) {
        repository.save(receipt);
    }

    @Override
    public Receipt getById(ReceiptId id) {
        return repository.findById(id)
                .orElseThrow(() -> new ReceiptNotFoundException(id));
    }

    @Override
    public List<Receipt> findAllByExpenseId(ExpenseId expenseId) {
        return repository.findAllByExpenseIdOrderByUploadedAtAscFileNameAsc(expenseId);
    }

    @Override
    public Map<ExpenseId, Integer> countByExpenseIds(Collection<ExpenseId> expenseIds) {
        if (expenseIds.isEmpty()) {
            return Map.of();
        }
        return repository.countByExpenseIds(expenseIds).stream()
                .collect(Collectors.toMap(row -> (ExpenseId) row[0], row -> ((Long) row[1]).intValue()));
    }

    @Override
    public void delete(Receipt receipt) {
        repository.delete(receipt);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }
}
