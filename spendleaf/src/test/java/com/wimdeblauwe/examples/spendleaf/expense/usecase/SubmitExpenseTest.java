package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotDraftException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class SubmitExpenseTest {

    private InMemoryExpenseRepository repository;
    private SubmitExpense submitExpense;

    @BeforeEach
    void setUp() {
        repository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        submitExpense = new SubmitExpense(repository);
    }

    @Test
    void testSubmit() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(ALICE).build());

        Expense expense = submitExpense.execute(ALICE, id);

        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
        assertThat(repository.getById(id).getStatus()).isEqualTo(ExpenseStatus.SUBMITTED);
    }

    @Test
    void testSubmit_expenseOfSomebodyElse() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(BOB).build());

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> submitExpense.execute(ALICE, id));
        assertThat(repository.getById(id).getStatus()).isEqualTo(ExpenseStatus.DRAFT);
    }

    @Test
    void testSubmit_alreadySubmitted() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(ALICE).status(ExpenseStatus.SUBMITTED).build());

        assertThatExceptionOfType(ExpenseNotDraftException.class)
                .isThrownBy(() -> submitExpense.execute(ALICE, id));
    }
}
