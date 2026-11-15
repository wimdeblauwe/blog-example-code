package com.wimdeblauwe.examples.spendleaf.expense.repository;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseCategory;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.ExpenseStatus;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;

import java.time.LocalDate;

interface SpringDataJpaExpenseRepository extends CrudRepository<Expense, ExpenseId>,
        PagingAndSortingRepository<Expense, ExpenseId> {

    /**
     * Shared by the query and its count query, so the total number of expenses matches the filter.
     * A parameter that is {@code null} does not filter.
     */
    String FROM_WHERE = """
            from Expense e left join Project p on p.id = e.project
            where (:pattern is null
                   or lower(e.description) like :pattern escape '\\'
                   or lower(p.name) like :pattern escape '\\')
              and (:category is null or e.category = :category)
              and (:status is null or e.status = :status)
              and (cast(:from as LocalDate) is null or e.date >= :from)
              and (cast(:to as LocalDate) is null or e.date <= :to)
            """;

    /**
     * Joins the project of each expense, so the result can be filtered and sorted on {@code p.name}.
     * There is no association between the two: an expense only knows the id of its project.
     *
     * @param pattern a {@code like} pattern in lower case, see {@link JpaExpenseRepository}
     */
    @Query(value = "select e " + FROM_WHERE,
            countQuery = "select count(e) " + FROM_WHERE)
    Page<Expense> findAllWithProject(@Nullable String pattern,
                                     @Nullable ExpenseCategory category,
                                     @Nullable ExpenseStatus status,
                                     @Nullable LocalDate from,
                                     @Nullable LocalDate to,
                                     Pageable pageable);
}
