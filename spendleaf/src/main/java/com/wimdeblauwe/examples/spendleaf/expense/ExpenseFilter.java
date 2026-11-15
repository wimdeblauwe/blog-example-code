package com.wimdeblauwe.examples.spendleaf.expense;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

/**
 * Which expenses to find. Each criterion that is {@code null} does not filter.
 *
 * @param text     text to find in the description or the name of the project, ignoring case
 * @param category the category of the expense
 * @param status   the status of the expense
 * @param from     the first date, inclusive
 * @param to       the last date, inclusive
 */
public record ExpenseFilter(@Nullable String text,
                            @Nullable ExpenseCategory category,
                            @Nullable ExpenseStatus status,
                            @Nullable LocalDate from,
                            @Nullable LocalDate to) {
    public ExpenseFilter {
        text = text == null || text.isBlank() ? null : text.strip();
    }

    public static ExpenseFilter none() {
        return new ExpenseFilter(null, null, null, null, null);
    }

    public boolean isEmpty() {
        return text == null && category == null && status == null && from == null && to == null;
    }
}
