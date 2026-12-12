package com.wimdeblauwe.examples.spendleaf.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ExpenseTest {

    @Test
    void newExpenseIsDraft() {
        Expense expense = expense().build();

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.DRAFT);
        assertThat(expense.isDraft()).isTrue();
    }

    @Test
    void submit() {
        Expense expense = expense().build();

        expense.submit();

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
        assertThat(expense.isDraft()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ExpenseStatus.class, names = "DRAFT", mode = EnumSource.Mode.EXCLUDE)
    void onlyDraftCanBeSubmitted(ExpenseStatus status) {
        Expense expense = expense().status(status).build();

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(expense::submit);
        assertThat(expense.getStatus()).isEqualTo(status);
    }
}
