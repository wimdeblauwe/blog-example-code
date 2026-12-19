package com.wimdeblauwe.examples.spendleaf.expense;

import com.wimdeblauwe.examples.spendleaf.infrastructure.vo.Username;
import com.wimdeblauwe.examples.spendleaf.project.ProjectId;
import io.github.wimdeblauwe.jpearl.AbstractEntity;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import org.jspecify.annotations.Nullable;

import java.time.LocalDate;

@Entity
public class Expense extends AbstractEntity<ExpenseId> {
    private Username owner;
    private String description;
    private Amount amount;
    private LocalDate date;
    @Enumerated(EnumType.STRING)
    private ExpenseCategory category;
    private @Nullable ProjectId project;
    private boolean billable;
    private @Nullable String notes;
    @Enumerated(EnumType.STRING)
    private ExpenseStatus status;
    private @Nullable RejectionReason rejectionReason;

    protected Expense() {
    }

    public Expense(ExpenseId id,
                   Username owner,
                   String description,
                   Amount amount,
                   LocalDate date,
                   ExpenseCategory category,
                   @Nullable ProjectId project,
                   boolean billable,
                   @Nullable String notes) {
        super(id);
        this.owner = owner;
        this.description = description;
        this.amount = amount;
        this.date = date;
        this.category = category;
        this.project = project;
        this.billable = billable;
        this.notes = notes;
        this.status = ExpenseStatus.DRAFT;
    }

    public Username getOwner() {
        return owner;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Amount getAmount() {
        return amount;
    }

    public void setAmount(Amount amount) {
        this.amount = amount;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public ExpenseCategory getCategory() {
        return category;
    }

    public void setCategory(ExpenseCategory category) {
        this.category = category;
    }

    public @Nullable ProjectId getProject() {
        return project;
    }

    public void setProject(@Nullable ProjectId project) {
        this.project = project;
    }

    public boolean isBillable() {
        return billable;
    }

    public void setBillable(boolean billable) {
        this.billable = billable;
    }

    public @Nullable String getNotes() {
        return notes;
    }

    public void setNotes(@Nullable String notes) {
        this.notes = notes;
    }

    public ExpenseStatus getStatus() {
        return status;
    }

    public void setStatus(ExpenseStatus status) {
        this.status = status;
    }

    /**
     * Why the manager rejected the expense. {@code null} when it is not rejected.
     */
    public @Nullable RejectionReason getRejectionReason() {
        return rejectionReason;
    }

    /**
     * Whether the expense is still a draft. Only a draft can be changed, submitted or deleted.
     */
    public boolean isDraft() {
        return status == ExpenseStatus.DRAFT;
    }

    /**
     * Whether the user can see the expense and its receipts: the owner always, a manager once it is submitted.
     *
     * @param manager whether the user is a manager
     */
    public boolean isVisibleTo(Username user, boolean manager) {
        return owner.equals(user) || (manager && !isDraft());
    }

    /**
     * Throws when the expense is no longer a draft.
     */
    public void validateIsDraft() {
        if (!isDraft()) {
            throw new ExpenseNotDraftException(getId(), status);
        }
    }

    /**
     * Submits the expense for approval by a manager.
     */
    public void submit() {
        validateIsDraft();
        status = ExpenseStatus.SUBMITTED;
    }

    /**
     * Approves the submitted expense. A manager can't approve an expense of their own.
     */
    public void approve(Username manager) {
        validateCanBeDecidedBy(manager);
        status = ExpenseStatus.APPROVED;
    }

    /**
     * Rejects the submitted expense. A manager can't reject an expense of their own.
     */
    public void reject(Username manager, RejectionReason reason) {
        validateCanBeDecidedBy(manager);
        status = ExpenseStatus.REJECTED;
        rejectionReason = reason;
    }

    private void validateCanBeDecidedBy(Username manager) {
        if (status != ExpenseStatus.SUBMITTED) {
            throw new ExpenseNotSubmittedException(getId(), status);
        }
        if (owner.equals(manager)) {
            throw new OwnExpenseDecisionException(getId());
        }
    }
}
