package com.wimdeblauwe.examples.spendleaf.expense;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.REASON;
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

    @Test
    void approve() {
        Expense expense = expense().owner(ALICE).status(ExpenseStatus.SUBMITTED).build();

        expense.approve(CAROL);

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.APPROVED);
    }

    @Test
    void reject() {
        Expense expense = expense().owner(ALICE).status(ExpenseStatus.SUBMITTED).build();

        expense.reject(CAROL, REASON);

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.REJECTED);
        assertThat(expense.getRejectionReason()).isEqualTo(REASON);
    }

    @ParameterizedTest
    @EnumSource(value = ExpenseStatus.class, names = "SUBMITTED", mode = EnumSource.Mode.EXCLUDE)
    void onlySubmittedCanBeApprovedOrRejected(ExpenseStatus status) {
        Expense expense = expense().owner(ALICE).status(status).build();

        assertThatExceptionOfType(ExpenseNotSubmittedException.class)
                .isThrownBy(() -> expense.approve(CAROL));
        assertThatExceptionOfType(ExpenseNotSubmittedException.class)
                .isThrownBy(() -> expense.reject(CAROL, REASON));
        assertThat(expense.getStatus()).isEqualTo(status);
    }

    @Test
    void managerCanNotDecideOnOwnExpense() {
        Expense expense = expense().owner(CAROL).status(ExpenseStatus.SUBMITTED).build();

        assertThatExceptionOfType(OwnExpenseDecisionException.class)
                .isThrownBy(() -> expense.approve(CAROL));
        assertThatExceptionOfType(OwnExpenseDecisionException.class)
                .isThrownBy(() -> expense.reject(CAROL, REASON));
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void ownerSeesTheirExpense() {
        Expense expense = expense().owner(ALICE).build();

        assertThat(expense.isVisibleTo(ALICE, false)).isTrue();
    }

    @Test
    void otherEmployeeDoesNotSeeTheExpense() {
        Expense expense = expense().owner(ALICE).status(ExpenseStatus.SUBMITTED).build();

        assertThat(expense.isVisibleTo(BOB, false)).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = ExpenseStatus.class, names = "DRAFT", mode = EnumSource.Mode.EXCLUDE)
    void managerSeesExpenseOnceSubmitted(ExpenseStatus status) {
        Expense expense = expense().owner(ALICE).status(status).build();

        assertThat(expense.isVisibleTo(CAROL, true)).isTrue();
    }

    @Test
    void managerDoesNotSeeDraftOfSomebodyElse() {
        Expense expense = expense().owner(ALICE).build();

        assertThat(expense.isVisibleTo(CAROL, true)).isFalse();
    }
}
