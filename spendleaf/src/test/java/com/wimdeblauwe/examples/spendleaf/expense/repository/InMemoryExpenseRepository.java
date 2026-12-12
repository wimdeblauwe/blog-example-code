package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.Project;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import com.wimdeblauwe.examples.spendleaf.project.repository.ProjectRepository;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static java.util.Comparator.comparing;
import static java.util.Comparator.naturalOrder;
import static java.util.Comparator.nullsLast;

/**
 * In-memory implementation for use case tests.
 * Without a sort, it pages in insertion order.
 * Sorting on the project sorts on the project's name, and the text of a filter is also found in the project's name,
 * as the JPA implementation does.
 */
public class InMemoryExpenseRepository implements ExpenseRepository {
    private final ProjectRepository projectRepository;
    // Nulls last, so a descending sort puts them first: the same as PostgreSQL does by default
    private final Map<String, Comparator<Expense>> comparators = Map.of(
            "id", comparing(expense -> expense.getId().getId()),
            "description", comparing(Expense::getDescription),
            "amount", comparing(expense -> expense.getAmount().value()),
            "date", comparing(Expense::getDate),
            "category", comparing(Expense::getCategory),
            "project", comparing(this::projectName, nullsLast(naturalOrder())),
            "billable", comparing(Expense::isBillable),
            "notes", comparing(Expense::getNotes, nullsLast(naturalOrder())),
            "status", comparing(Expense::getStatus));

    private final Map<ExpenseId, Expense> values = new LinkedHashMap<>();

    public InMemoryExpenseRepository(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public ExpenseId nextId() {
        return new ExpenseId(UUID.randomUUID());
    }

    @Override
    public void save(Expense expense) {
        values.put(expense.getId(), expense);
    }

    @Override
    public Expense getById(ExpenseId id) {
        Expense expense = values.get(id);
        if (expense == null) {
            throw new ExpenseNotFoundException(id);
        }
        return expense;
    }

    @Override
    public Expense getByIdAndOwner(ExpenseId id, Username owner) {
        Expense expense = values.get(id);
        if (expense == null || !expense.getOwner().equals(owner)) {
            throw new ExpenseNotFoundException(id);
        }
        return expense;
    }

    @Override
    public Page<Expense> findAll(Username owner, ExpenseFilter filter, Pageable pageable) {
        List<Expense> matching = values.values().stream()
                .filter(expense -> expense.getOwner().equals(owner))
                .filter(expense -> matches(filter, expense))
                .sorted(comparator(pageable.getSort()))
                .toList();
        return page(matching, pageable);
    }

    @Override
    public Page<Expense> findAllToApprove(Username manager, Pageable pageable) {
        List<Expense> matching = values.values().stream()
                .filter(expense -> expense.getStatus() == ExpenseStatus.SUBMITTED)
                .filter(expense -> !expense.getOwner().equals(manager))
                .sorted(comparator(pageable.getSort()))
                .toList();
        return page(matching, pageable);
    }

    private static Page<Expense> page(List<Expense> matching, Pageable pageable) {
        List<Expense> content = matching.stream()
                .skip(pageable.getOffset())
                .limit(pageable.getPageSize())
                .toList();
        return new PageImpl<>(content, pageable, matching.size());
    }

    @Override
    public long count() {
        return values.size();
    }

    @Override
    public void delete(Expense expense) {
        values.remove(expense.getId());
    }

    @Override
    public void deleteAll() {
        values.clear();
    }

    private boolean matches(ExpenseFilter filter, Expense expense) {
        return (filter.text() == null || contains(expense.getDescription(), filter.text())
                || contains(projectName(expense), filter.text()))
               && (filter.category() == null || expense.getCategory() == filter.category())
               && (filter.status() == null || expense.getStatus() == filter.status())
               && (filter.from() == null || !expense.getDate().isBefore(filter.from()))
               && (filter.to() == null || !expense.getDate().isAfter(filter.to()));
    }

    private static boolean contains(@Nullable String value, String text) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT));
    }

    private @Nullable String projectName(Expense expense) {
        ProjectId projectId = expense.getProject();
        return projectRepository.findAll().stream()
                .filter(project -> project.getId().equals(projectId))
                .map(Project::getName)
                .findFirst()
                .orElse(null);
    }

    private Comparator<Expense> comparator(Sort sort) {
        Comparator<Expense> result = (first, second) -> 0;
        for (Sort.Order order : sort) {
            Comparator<Expense> comparator = comparators.get(order.getProperty());
            if (comparator == null) {
                throw new IllegalArgumentException("Unknown sort property for Expense: " + order.getProperty());
            }
            result = result.thenComparing(order.isAscending() ? comparator : comparator.reversed());
        }
        return result;
    }
}
