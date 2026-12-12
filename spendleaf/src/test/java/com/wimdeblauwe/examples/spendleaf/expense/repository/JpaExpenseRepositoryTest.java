package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.Amount;
import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.expense.RejectionReason;
import com.wimdeblauwe.examples.spendleaf.infrastructure.test.SpendleafDataJpaTest;
import com.wimdeblauwe.examples.spendleaf.project.Project;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import com.wimdeblauwe.examples.spendleaf.project.repository.ProjectRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.jdbc.core.simple.JdbcClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.expense;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.ALICE;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.BOB;
import static com.wimdeblauwe.examples.spendleaf.expense.ExpenseMother.CAROL;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

@SpendleafDataJpaTest
class JpaExpenseRepositoryTest {

    @Autowired
    private JpaExpenseRepository repository;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcClient jdbcClient;
    @Autowired
    private ProjectRepository projectRepository;

    @Test
    void testSave() {
        ProjectId projectId = saveProject("Atlas");
        ExpenseId id = repository.nextId();
        repository.save(expense()
                                .id(id)
                                .owner(BOB)
                                .description("Hotel Ghent, 2 nights")
                                .amount(Amount.ofEuros("238.00"))
                                .date(LocalDate.of(2026, 11, 10))
                                .category(ExpenseCategory.TRAVEL)
                                .project(projectId)
                                .billable(true)
                                .notes("Workshop at the client")
                                .build());
        entityManager.flush();
        entityManager.clear();

        Map<String, Object> row = jdbcClient.sql("SELECT * FROM expense").query().singleRow();
        assertThat(row.get("id")).isEqualTo(id.getId());
        assertThat(row.get("owner")).isEqualTo("bob");
        assertThat(row.get("description")).isEqualTo("Hotel Ghent, 2 nights");
        assertThat(row.get("amount")).isEqualTo(new BigDecimal("238.00"));
        assertThat(row.get("date")).isEqualTo(java.sql.Date.valueOf(LocalDate.of(2026, 11, 10)));
        assertThat(row.get("category")).isEqualTo("TRAVEL");
        assertThat(row.get("project")).isEqualTo(projectId.getId());
        assertThat(row.get("billable")).isEqualTo(true);
        assertThat(row.get("notes")).isEqualTo("Workshop at the client");
        assertThat(row.get("status")).isEqualTo("DRAFT");
    }

    @Test
    void testGetById() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).amount(Amount.ofEuros("42.50")).build());
        entityManager.flush();
        entityManager.clear();

        Expense expense = repository.getById(id);
        assertThat(expense.getId()).isEqualTo(id);
        assertThat(expense.getOwner()).isEqualTo(ALICE);
        assertThat(expense.getAmount()).isEqualTo(Amount.ofEuros("42.50"));
        assertThat(expense.getStatus()).isEqualTo(ExpenseStatus.DRAFT);
    }

    @Test
    void testGetById_unknownId() {
        ExpenseId id = new ExpenseId(UUID.randomUUID());

        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> repository.getById(id));
    }

    @Test
    void testGetByIdAndOwner() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).owner(ALICE).build());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.getByIdAndOwner(id, ALICE).getId()).isEqualTo(id);
        assertThatExceptionOfType(ExpenseNotFoundException.class)
                .isThrownBy(() -> repository.getByIdAndOwner(id, BOB));
    }

    @Test
    void testFindAll_onlyExpensesOfTheOwner() {
        saveExpense(expense().description("Taxi of Alice").owner(ALICE));
        saveExpense(expense().description("Taxi of Bob").owner(BOB));
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.findAll(BOB, ExpenseFilter.none(), PageRequest.of(0, 10)).getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Taxi of Bob");
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void testFindAllToApprove() {
        saveExpense(expense().description("Submitted by Alice").owner(ALICE).status(ExpenseStatus.SUBMITTED));
        saveExpense(expense().description("Submitted by Bob").owner(BOB).status(ExpenseStatus.SUBMITTED));
        saveExpense(expense().description("Submitted by Carol").owner(CAROL).status(ExpenseStatus.SUBMITTED));
        saveExpense(expense().description("Draft of Alice").owner(ALICE));
        saveExpense(expense().description("Approved for Bob").owner(BOB).status(ExpenseStatus.APPROVED));
        entityManager.flush();
        entityManager.clear();

        Page<Expense> page = repository.findAllToApprove(CAROL, PageRequest.of(0, 10, Sort.by("description")));

        assertThat(page.getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Submitted by Alice", "Submitted by Bob");
        assertThat(page.getTotalElements()).isEqualTo(2);
    }

    @Test
    void testSave_rejectionReason() {
        ExpenseId id = repository.nextId();
        Expense expense = expense().id(id).owner(ALICE).status(ExpenseStatus.SUBMITTED).build();
        expense.reject(CAROL, new RejectionReason("The receipt is missing"));
        repository.save(expense);
        entityManager.flush();
        entityManager.clear();

        assertThat(jdbcClient.sql("SELECT rejection_reason FROM expense").query(String.class).single())
                .isEqualTo("The receipt is missing");
        assertThat(repository.getById(id).getRejectionReason()).isEqualTo(new RejectionReason("The receipt is missing"));
    }

    @Test
    void testSave_noRejectionReason() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());
        entityManager.flush();
        entityManager.clear();

        assertThat(repository.getById(id).getRejectionReason()).isNull();
    }

    @Test
    void testDelete() {
        ExpenseId id = repository.nextId();
        repository.save(expense().id(id).build());
        ExpenseId other = repository.nextId();
        repository.save(expense().id(other).build());
        entityManager.flush();
        entityManager.clear();

        repository.delete(repository.getById(id));
        entityManager.flush();
        entityManager.clear();

        assertThat(jdbcClient.sql("SELECT id FROM expense").query(UUID.class).list()).containsExactly(other.getId());
    }

    @Test
    void testFindAll_pagedAndSortedByAmount() {
        repository.save(expense().id(repository.nextId()).description("Taxi").amount(Amount.ofEuros("42.50")).build());
        repository.save(expense().id(repository.nextId()).description("Hotel").amount(Amount.ofEuros("238.00")).build());
        repository.save(expense().id(repository.nextId()).description("Lunch").amount(Amount.ofEuros("18.00")).build());
        entityManager.flush();
        entityManager.clear();

        Page<Expense> page = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 2, Sort.by("amount").descending()));

        assertThat(page.getTotalElements()).isEqualTo(3);
        assertThat(page.getTotalPages()).isEqualTo(2);
        assertThat(page.getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Hotel", "Taxi");
    }

    @Test
    void testFindAll_sortedByProjectName() {
        // Saved in another order than their names, so sorting on the id would give another result
        ProjectId draco = saveProject("Draco");
        ProjectId atlas = saveProject("Atlas");
        ProjectId cygnus = saveProject("Cygnus");
        repository.save(expense().id(repository.nextId()).description("Taxi").project(cygnus).build());
        repository.save(expense().id(repository.nextId()).description("Hotel").project(draco).build());
        repository.save(expense().id(repository.nextId()).description("Lunch").project(null).build());
        repository.save(expense().id(repository.nextId()).description("Train").project(atlas).build());
        entityManager.flush();
        entityManager.clear();

        Page<Expense> page = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10, Sort.by("project")));

        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Train", "Taxi", "Hotel", "Lunch");
    }

    @Test
    void testFindAll_sortedByProjectNameKeepsTheRequestedSort() {
        Sort sort = Sort.by("project").descending();

        Page<Expense> page = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10, sort));

        assertThat(page.getSort()).isEqualTo(sort);
    }

    @Test
    void testFindAll_sortedByProjectNameDescending() {
        ProjectId atlas = saveProject("Atlas");
        ProjectId borealis = saveProject("Borealis");
        repository.save(expense().id(repository.nextId()).description("Train").project(atlas).build());
        repository.save(expense().id(repository.nextId()).description("Lunch").project(null).build());
        repository.save(expense().id(repository.nextId()).description("Hotel").project(borealis).build());
        entityManager.flush();
        entityManager.clear();

        Page<Expense> page = repository.findAll(ALICE, ExpenseFilter.none(), PageRequest.of(0, 10, Sort.by("project").descending()));

        assertThat(page.getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Lunch", "Hotel", "Train");
    }

    @Test
    void testFindAll_noFilterIncludesExpensesWithoutProject() {
        ProjectId atlas = saveProject("Atlas");
        saveExpense(expense().description("Train").project(atlas));
        saveExpense(expense().description("Lunch").project(null));

        assertThat(descriptions(ExpenseFilter.none())).containsExactlyInAnyOrder("Train", "Lunch");
    }

    @Test
    void testFindAll_textInDescriptionIgnoringCase() {
        saveExpense(expense().description("Hotel Ghent, 2 nights"));
        saveExpense(expense().description("Taxi to the hotel"));
        saveExpense(expense().description("Lunch"));

        assertThat(descriptions(textFilter("HOTEL"))).containsExactlyInAnyOrder("Hotel Ghent, 2 nights", "Taxi to the hotel");
    }

    @Test
    void testFindAll_textInProjectName() {
        ProjectId atlas = saveProject("Atlas");
        ProjectId draco = saveProject("Draco");
        saveExpense(expense().description("Train").project(atlas));
        saveExpense(expense().description("Hotel").project(draco));
        saveExpense(expense().description("Lunch").project(null));

        assertThat(descriptions(textFilter("atl"))).containsExactly("Train");
    }

    @Test
    void testFindAll_wildcardsInTextOnlyMatchThemselves() {
        saveExpense(expense().description("50% discount"));
        saveExpense(expense().description("500 sheets of paper"));
        saveExpense(expense().description("printer_ink"));
        saveExpense(expense().description("printer ink"));
        saveExpense(expense().description("C:\\temp"));

        assertThat(descriptions(textFilter("50%"))).containsExactly("50% discount");
        assertThat(descriptions(textFilter("r_i"))).containsExactly("printer_ink");
        assertThat(descriptions(textFilter("%"))).containsExactly("50% discount");
        assertThat(descriptions(textFilter("\\"))).containsExactly("C:\\temp");
    }

    @Test
    void testFindAll_category() {
        saveExpense(expense().description("Train").category(ExpenseCategory.TRAVEL));
        saveExpense(expense().description("Lunch").category(ExpenseCategory.MEALS));

        assertThat(descriptions(new ExpenseFilter(null, ExpenseCategory.MEALS, null, null, null)))
                .containsExactly("Lunch");
    }

    @Test
    void testFindAll_status() {
        saveExpense(expense().description("Train"));
        Expense lunch = expense().id(repository.nextId()).description("Lunch").build();
        lunch.setStatus(ExpenseStatus.SUBMITTED);
        repository.save(lunch);

        assertThat(descriptions(new ExpenseFilter(null, null, ExpenseStatus.SUBMITTED, null, null)))
                .containsExactly("Lunch");
    }

    @Test
    void testFindAll_dateRangeIncludesBothEnds() {
        saveExpense(expense().description("Before").date(LocalDate.of(2026, 10, 31)));
        saveExpense(expense().description("First day").date(LocalDate.of(2026, 11, 1)));
        saveExpense(expense().description("Last day").date(LocalDate.of(2026, 11, 30)));
        saveExpense(expense().description("After").date(LocalDate.of(2026, 12, 1)));

        assertThat(descriptions(new ExpenseFilter(null, null, null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))))
                .containsExactlyInAnyOrder("First day", "Last day");
        assertThat(descriptions(new ExpenseFilter(null, null, null, LocalDate.of(2026, 11, 30), null)))
                .containsExactlyInAnyOrder("Last day", "After");
        assertThat(descriptions(new ExpenseFilter(null, null, null, null, LocalDate.of(2026, 11, 1))))
                .containsExactlyInAnyOrder("Before", "First day");
    }

    @Test
    void testFindAll_combinedFilterCountsOnlyMatchingExpenses() {
        for (int i = 1; i <= 5; i++) {
            saveExpense(expense().description("Taxi " + i).category(ExpenseCategory.TRAVEL));
            saveExpense(expense().description("Taxi lunch " + i).category(ExpenseCategory.MEALS));
        }
        entityManager.flush();
        entityManager.clear();

        Page<Expense> page = repository.findAll(ALICE, new ExpenseFilter("taxi", ExpenseCategory.TRAVEL, null, null, null),
                                                PageRequest.of(1, 2, Sort.by("description")));

        assertThat(page.getTotalElements()).isEqualTo(5);
        assertThat(page.getTotalPages()).isEqualTo(3);
        assertThat(page.getContent())
                .extracting(Expense::getDescription)
                .containsExactly("Taxi 3", "Taxi 4");
    }

    private static ExpenseFilter textFilter(String text) {
        return new ExpenseFilter(text, null, null, null, null);
    }

    private void saveExpense(ExpenseMother.Builder builder) {
        repository.save(builder.id(repository.nextId()).build());
    }

    private List<String> descriptions(ExpenseFilter filter) {
        entityManager.flush();
        entityManager.clear();
        return repository.findAll(ALICE, filter, PageRequest.of(0, 50)).getContent().stream()
                .map(Expense::getDescription)
                .toList();
    }

    private ProjectId saveProject(String name) {
        ProjectId id = projectRepository.nextId();
        projectRepository.save(new Project(id, name));
        return id;
    }
}
