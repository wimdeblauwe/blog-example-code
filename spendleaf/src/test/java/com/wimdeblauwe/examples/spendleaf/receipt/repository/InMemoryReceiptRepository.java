package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptNotFoundException;

import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * In-memory implementation for use case tests.
 */
public class InMemoryReceiptRepository implements ReceiptRepository {
    private final Map<ReceiptId, Receipt> values = new LinkedHashMap<>();

    @Override
    public ReceiptId nextId() {
        return new ReceiptId(UUID.randomUUID());
    }

    @Override
    public void save(Receipt receipt) {
        values.put(receipt.getId(), receipt);
    }

    @Override
    public Receipt getById(ReceiptId id) {
        Receipt receipt = values.get(id);
        if (receipt == null) {
            throw new ReceiptNotFoundException(id);
        }
        return receipt;
    }

    @Override
    public List<Receipt> findAllByExpenseId(ExpenseId expenseId) {
        return values.values().stream()
                .filter(receipt -> receipt.getExpenseId().equals(expenseId))
                .sorted(Comparator.comparing(Receipt::getUploadedAt).thenComparing(Receipt::getFileName))
                .toList();
    }

    @Override
    public Map<ExpenseId, Integer> countByExpenseIds(Collection<ExpenseId> expenseIds) {
        return values.values().stream()
                .filter(receipt -> expenseIds.contains(receipt.getExpenseId()))
                .collect(Collectors.groupingBy(Receipt::getExpenseId, Collectors.summingInt(receipt -> 1)));
    }

    @Override
    public void delete(Receipt receipt) {
        values.remove(receipt.getId());
    }

    @Override
    public void deleteAll() {
        values.clear();
    }

    public int count() {
        return values.size();
    }
}
