package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.jspecify.annotations.Nullable;

import java.util.UUID;

/**
 * Stores a reference to an expense, like {@code Receipt.expenseId}, as a UUID column.
 */
@Converter(autoApply = true)
class ExpenseIdAttributeConverter implements AttributeConverter<ExpenseId, UUID> {
    @Override
    public @Nullable UUID convertToDatabaseColumn(@Nullable ExpenseId attribute) {
        return attribute != null ? attribute.getId() : null;
    }

    @Override
    public @Nullable ExpenseId convertToEntityAttribute(@Nullable UUID dbData) {
        return dbData != null ? new ExpenseId(dbData) : null;
    }
}
