package com.wimdeblauwe.examples.spendleaf.expense.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.Expense;
import com.wimdeblauwe.examples.spendleaf.expense.repository.ExpenseRepository;
import com.wimdeblauwe.examples.spendleaf.infrastructure.stereotype.UseCase;
import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

@UseCase(readOnly = true)
public class GetExpensesToApprove {
    // The expenses that have waited the longest come first. The id keeps rows of the same date on their page.
    private static final Sort OLDEST_FIRST = Sort.by("date", "id");

    private final ExpenseRepository repository;

    public GetExpensesToApprove(ExpenseRepository repository) {
        this.repository = repository;
    }

    public Page<Expense> execute(Username manager, Pageable pageable) {
        return repository.findAllToApprove(manager,
                                           PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), OLDEST_FIRST));
    }
}
