package com.wimdeblauwe.examples.spendleaf.expense.web;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * The search and filters above the table of expenses, bound from the query string: {@code /expenses?q=hotel&category=TRAVEL}.
 */
public record ExpenseSearchFormData(@Nullable String q,
                                    @Nullable ExpenseCategory category,
                                    @Nullable ExpenseStatus status,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate from,
                                    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable LocalDate to) {

    public ExpenseFilter toFilter() {
        return new ExpenseFilter(q, category, status, from, to);
    }

    /**
     * Whether the user did not search or filter, so an empty page means there are no expenses at all.
     */
    public boolean isEmpty() {
        return toFilter().isEmpty();
    }
}
