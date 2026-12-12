package com.wimdeblauwe.examples.spendleaf.approval.web;

import com.wimdeblauwe.examples.spendleaf.expense.ExpenseId;
import com.wimdeblauwe.examples.spendleaf.expense.RejectionReason;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RejectExpensesFormData {
    @NotEmpty
    private List<UUID> ids = new ArrayList<>();
    @NotBlank
    @Size(max = RejectionReason.MAX_LENGTH)
    private @Nullable String reason;
    // Whether the dialog was opened from the menu of a row, and not with Reject selected
    private boolean fromRowMenu;

    public static RejectExpensesFormData of(List<UUID> ids, boolean fromRowMenu) {
        RejectExpensesFormData formData = new RejectExpensesFormData();
        formData.setIds(ids);
        formData.setFromRowMenu(fromRowMenu);
        return formData;
    }

    public List<ExpenseId> toExpenseIds() {
        return ids.stream().map(ExpenseId::new).toList();
    }

    public RejectionReason toRejectionReason() {
        return new RejectionReason(reason);
    }

    public List<UUID> getIds() {
        return ids;
    }

    public void setIds(List<UUID> ids) {
        this.ids = ids;
    }

    public @Nullable String getReason() {
        return reason;
    }

    public void setReason(@Nullable String reason) {
        this.reason = reason;
    }

    public boolean isFromRowMenu() {
        return fromRowMenu;
    }

    public void setFromRowMenu(boolean fromRowMenu) {
        this.fromRowMenu = fromRowMenu;
    }
}
