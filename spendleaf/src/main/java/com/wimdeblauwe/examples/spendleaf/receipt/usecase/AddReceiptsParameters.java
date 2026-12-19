package com.wimdeblauwe.examples.spendleaf.receipt.usecase;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import org.springframework.util.Assert;

import java.util.List;

public record AddReceiptsParameters(ExpenseId expenseId, List<ReceiptUpload> uploads) {
    public AddReceiptsParameters {
        Assert.notNull(expenseId, "The expenseId should not be null");
        Assert.notEmpty(uploads, "There should be at least one upload");
        uploads = List.copyOf(uploads);
    }
}
