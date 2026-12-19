package com.wimdeblauwe.examples.spendleaf.receipt.repository;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.receipt.Receipt;
import com.wimdeblauwe.examples.spendleaf.receipt.ReceiptId;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;

import java.util.Collection;
import java.util.List;

interface SpringDataJpaReceiptRepository extends CrudRepository<Receipt, ReceiptId> {

    // The receipts of one upload share the same time, so the file name decides between them
    List<Receipt> findAllByExpenseIdOrderByUploadedAtAscFileNameAsc(ExpenseId expenseId);

    // One row per expense: the id of the expense and its number of receipts
    @Query("select r.expenseId, count(r) from Receipt r where r.expenseId in :expenseIds group by r.expenseId")
    List<Object[]> countByExpenseIds(Collection<ExpenseId> expenseIds);
}
