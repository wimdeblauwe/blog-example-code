package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotSubmittedException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.OwnExpenseDecisionException;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class ApproveExpensesTest {

    private InMemoryExpenseRepository repository;
    private ApproveExpenses approveExpenses;

    @BeforeEach
    void setUp() {
        repository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        approveExpenses = new ApproveExpenses(repository);
    }

    @Test
    void testApprove() {
        ExpenseId hotel = saveSubmitted(ALICE);
        ExpenseId taxi = saveSubmitted(BOB);

        List<Expense> expenses = approveExpenses.execute(CAROL, List.of(hotel, taxi));

        assertThat(expenses).extracting(Expense::getId).containsExactly(hotel, taxi);
        assertThat(repository.getById(hotel).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
        assertThat(repository.getById(taxi).getStatus()).isEqualTo(ExpenseStatus.APPROVED);
    }

    @Test
    void testApprove_ownExpense() {
        ExpenseId id = saveSubmitted(CAROL);

        assertThatExceptionOfType(OwnExpenseDecisionException.class)
                .isThrownBy(() -> approveExpenses.execute(CAROL, List.of(id)));
    }

    @Test
    void testApprove_notSubmitted() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(ALICE).build());

        assertThatExceptionOfType(ExpenseNotSubmittedException.class)
                .isThrownBy(() -> approveExpenses.execute(CAROL, List.of(id)));
    }

    @Test
    void testApprove_unknownExpense() {
        ExpenseId id = new ExpenseId(UUID.randomUUID());

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> approveExpenses.execute(CAROL, List.of(id)));
    }

    private ExpenseId saveSubmitted(Username owner) {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(owner).status(ExpenseStatus.SUBMITTED).build());
        return id;
    }
}
