package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseNotFoundException;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.util.Locale;
import java.util.UUID;

@Repository
class JpaExpenseRepository implements ExpenseRepository {
    private final SpringDataJpaExpenseRepository repository;

    JpaExpenseRepository(SpringDataJpaExpenseRepository repository) {
        this.repository = repository;
    }

    @Override
    public ExpenseId nextId() {
        return new ExpenseId(UUID.randomUUID());
    }

    @Override
    public void save(Expense expense) {
        repository.save(expense);
    }

    @Override
    public Expense getById(ExpenseId id) {
        return repository.findById(id)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    @Override
    public Expense getByIdAndOwner(ExpenseId id, Username owner) {
        return repository.findByIdAndOwner(id, owner)
                .orElseThrow(() -> new ExpenseNotFoundException(id));
    }

    @Override
    public Page<Expense> findAll(Username owner, ExpenseFilter filter, Pageable pageable) {
        Page<Expense> page = repository.findAllWithProject(owner,
                                                           likePattern(filter.text()),
                                                           filter.category(),
                                                           filter.status(),
                                                           filter.from(),
                                                           filter.to(),
                                                           PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                                                                          sortProjectByName(pageable.getSort())));
        // Return the page with the sort that was asked for, so the table still sees it sorted on "project"
        return new PageImpl<>(page.getContent(), pageable, page.getTotalElements());
    }

    @Override
    public Page<Expense> findAllToApprove(Username manager, Pageable pageable) {
        return repository.findAllByStatusAndOwnerNot(ExpenseStatus.SUBMITTED, manager, pageable);
    }

    @Override
    public long count() {
        return repository.count();
    }

    @Override
    public void delete(Expense expense) {
        repository.delete(expense);
    }

    @Override
    public void deleteAll() {
        repository.deleteAll();
    }

    /**
     * Turns the text to find into a {@code like} pattern that finds it anywhere, ignoring case.
     * The wildcards {@code %} and {@code _} (and the escape character) are escaped, so they only match themselves.
     */
    static @Nullable String likePattern(@Nullable String text) {
        if (text == null) {
            return null;
        }
        String escaped = text.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }

    /**
     * An expense only stores the id of its project, so sorting on {@code project} sorts on the name of the joined
     * project instead.
     */
    private static Sort sortProjectByName(Sort sort) {
        return Sort.by(sort.stream()
                               .map(order -> order.getProperty().equals("project") ? order.withProperty("p.name") : order)
                               .toList());
    }
}
