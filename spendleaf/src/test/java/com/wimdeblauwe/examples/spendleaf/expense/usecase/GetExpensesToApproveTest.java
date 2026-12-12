package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.repository.InMemoryExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.project.repository.InMemoryProjectRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static org.assertj.core.api.Assertions.assertThat;

class GetExpensesToApproveTest {

    private InMemoryExpenseRepository repository;
    private GetExpensesToApprove getExpensesToApprove;

    @BeforeEach
    void setUp() {
        repository = new InMemoryExpenseRepository(new InMemoryProjectRepository());
        getExpensesToApprove = new GetExpensesToApprove(repository);
    }

    @Test
    void testGetExpensesToApprove_oldestFirst() {
        repository.save(expense().id(repository.nextId()).description("Taxi").owner(ALICE)
                                .date(LocalDate.of(2026, 11, 12)).status(ExpenseStatus.SUBMITTED).build());
        repository.save(expense().id(repository.nextId()).description("Hotel").owner(BOB)
                                .date(LocalDate.of(2026, 11, 10)).status(ExpenseStatus.SUBMITTED).build());
        repository.save(expense().id(repository.nextId()).description("Lunch of Carol").owner(CAROL)
                                .date(LocalDate.of(2026, 11, 9)).status(ExpenseStatus.SUBMITTED).build());
        repository.save(expense().id(repository.nextId()).description("Draft").owner(ALICE)
                                .date(LocalDate.of(2026, 11, 8)).build());

        // The sort that is asked for is ignored
        assertThat(getExpensesToApprove.execute(CAROL, PageRequest.of(0, 10, Sort.by("description"))).getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Hotel", "Taxi");
    }
}
