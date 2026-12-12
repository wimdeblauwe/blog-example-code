package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseFilter;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ExpenseRepository {
    ExpenseId nextId();

    void save(Expense expense);

    Expense getById(ExpenseId id);

    /**
     * Gets the expense, but only if it belongs to the owner. For an expense of somebody else, this throws the same
     * exception as for an expense that does not exist, so a user can't find out which ids exist.
     */
    Expense getByIdAndOwner(ExpenseId id, Username owner);

    /**
     * Finds the expenses of the owner that match the filter.
     */
    Page<Expense> findAll(Username owner, ExpenseFilter filter, Pageable pageable);

    /**
     * Finds the expenses that wait for the approval of the manager: the submitted expenses of everybody else.
     */
    Page<Expense> findAllToApprove(Username manager, Pageable pageable);

    long count();

    void delete(Expense expense);

    void deleteAll();
}
