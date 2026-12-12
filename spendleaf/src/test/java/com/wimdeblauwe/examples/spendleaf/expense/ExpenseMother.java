package com.wimdeblauwe.examples.spendleaf.expense;

import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.UUID;

public class ExpenseMother {

    public static final Username ALICE = new Username("alice");
    public static final Username BOB = new Username("bob");
    public static final Username CAROL = new Username("carol");
    public static final RejectionReason REASON = new RejectionReason("The receipt is missing");

    public static Builder expense() {
        return new Builder();
    }

    public static class Builder {
        private ExpenseId id = new ExpenseId(UUID.randomUUID());
        private Username owner = ALICE;
        private String description = "Hotel Ghent, 2 nights";
        private Amount amount = Amount.ofEuros("238.00");
        private LocalDate date = LocalDate.of(2026, 11, 10);
        private ExpenseCategory category = ExpenseCategory.TRAVEL;
        private @Nullable ProjectId project = null;
        private boolean billable = true;
        private @Nullable String notes = "Two nights for the workshop at the client's office in Ghent.";
        private ExpenseStatus status = ExpenseStatus.DRAFT;

        public Builder id(ExpenseId id) {
            this.id = id;
            return this;
        }

        public Builder owner(Username owner) {
            this.owner = owner;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder amount(Amount amount) {
            this.amount = amount;
            return this;
        }

        public Builder date(LocalDate date) {
            this.date = date;
            return this;
        }

        public Builder category(ExpenseCategory category) {
            this.category = category;
            return this;
        }

        public Builder project(@Nullable ProjectId project) {
            this.project = project;
            return this;
        }

        public Builder billable(boolean billable) {
            this.billable = billable;
            return this;
        }

        public Builder notes(@Nullable String notes) {
            this.notes = notes;
            return this;
        }

        public Builder status(ExpenseStatus status) {
            this.status = status;
            return this;
        }

        public Expense build() {
            Expense expense = new Expense(id, owner, description, amount, date, category, project, billable, notes);
            expense.setStatus(status);
            return expense;
        }
    }
}
