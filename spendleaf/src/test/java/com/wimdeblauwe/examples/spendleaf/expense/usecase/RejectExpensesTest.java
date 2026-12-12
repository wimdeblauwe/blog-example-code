package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotSubmittedException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.OwnExpenseDecisionException;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.REASON;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class RejectExpensesTest {

    private InMemoryExpenseRepository repository;
    private RejectExpenses rejectExpenses;

    @BeforeEach
    void setUp() {
        repository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        rejectExpenses = new RejectExpenses(repository);
    }

    @Test
    void testReject() {
        ExpenseId hotel = saveSubmitted(ALICE);
        ExpenseId taxi = saveSubmitted(BOB);

        List<Expense> expenses = rejectExpenses.execute(CAROL, List.of(hotel, taxi), REASON);

        assertThat(expenses).extracting(Expense::getId).containsExactly(hotel, taxi);
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.REJECTED);
        assertThat(repository.getById(hotel).getRejectionReason()).isEqualTo(REASON);
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.REJECTED);
    }

    @Test
    void testReject_ownExpense() {
        ExpenseId id = saveSubmitted(CAROL);

        assertThatExceptionOfType(OwnExpenseDecisionException.class)
                .isThrownBy(() -> rejectExpenses.execute(CAROL, List.of(id), REASON));
    }

    @Test
    void testReject_notSubmitted() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(ALICE).status(ExpenseStatus.APPROVED).build());

        assertThatExceptionOfType(ExpenseNotSubmittedException.class)
                .isThrownBy(() -> rejectExpenses.execute(CAROL, List.of(id), REASON));
    }

    private ExpenseId saveSubmitted(Username owner) {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(owner).status(ExpenseStatus.SUBMITTED).build());
        return id;
    }
}
